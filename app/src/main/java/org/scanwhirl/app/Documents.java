package org.scanwhirl.app;

import android.content.*;
import android.database.Cursor;
import android.graphics.*;
import android.graphics.pdf.PdfRenderer;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import android.provider.OpenableColumns;
import androidx.exifinterface.media.ExifInterface;
import org.scanwhirl.app.ui.theme.Tokens;

import java.io.*;
import java.util.*;
import java.util.function.BooleanSupplier;

final class Documents {
    static final long MAX_INPUT = 150_000_000L;
    static final int MAX_PAGES = 50;
    static final class InputTooLarge extends IOException {}
    static final class LockedOrUnreadable extends IOException {}
    static final class Result {
        final File file;
        final long original, target;
        Result(File f,long o,long t){file=f;original=o;target=t;}
        boolean smaller(){return file.length()<original;}
        boolean reached(){return smaller()&&file.length()<=target;}
    }
    final File root, staging;
    final ContentResolver resolver;
    Documents(Context c) {
        root=new File(c.getFilesDir(),"documents");
        staging=new File(c.getCacheDir(),"work");
        resolver=c.getContentResolver();
    }
    List<File> list() {
        File[] fs=root.listFiles(f->f.isFile()&&f.getName().endsWith(".pdf"));
        List<File> result=new ArrayList<>(fs==null?Collections.emptyList():Arrays.asList(fs));
        result.sort(Comparator.comparingLong(File::lastModified).reversed().thenComparing(File::getName));
        return result;
    }
    File temp() throws IOException {
        if (!staging.isDirectory()&&!staging.mkdirs()) throw new IOException("Work directory unavailable");
        return File.createTempFile("document-", ".pdf", staging);
    }
    String name(Uri u) {
        try(Cursor c=resolver.query(u,new String[]{OpenableColumns.DISPLAY_NAME},null,null,null)) {
            if(c!=null&&c.moveToFirst()&&!c.isNull(0))return clean(c.getString(0));
        }catch(RuntimeException ignored){}
        return "Document";
    }
    static String clean(String name) {
        String s=name.replaceAll("[\\p{Cntrl}\\p{Cf}\\\\/:*?\"<>|]"," ").trim();
        if(s.toLowerCase(Locale.ROOT).endsWith(".pdf"))s=s.substring(0,s.length()-4).trim();
        if(s.isEmpty()||s.equals(".")||s.equals("..")) return "Document";
        if(s.codePointCount(0,s.length())>56)s=s.substring(0,s.offsetByCodePoints(0,56)).trim();
        return s;
    }
    static String title(File f) {return f.getName().replaceFirst("(?i)\\.pdf$","");}
    synchronized File publish(File scratch,String title)throws IOException {
        if(!root.isDirectory()&&!root.mkdirs())throw new IOException("Library unavailable");
        String safe=clean(title);
        File dst=new File(root,safe+".pdf");
        for(int i=2;dst.exists();i++)dst=new File(root,safe+"-"+i+".pdf");
        File stage=File.createTempFile(".saving-",".part",root);
        try {
            try(InputStream in=new FileInputStream(scratch);FileOutputStream out=new FileOutputStream(stage)){
                transfer(in,out,MAX_INPUT); out.getFD().sync();
            }
            if(!stage.renameTo(dst))throw new IOException("Could not finish saving");
            return dst;
        } finally { if(stage.exists())stage.delete(); }
    }
    private long reportedSize(Uri uri){
        try(Cursor c=resolver.query(uri,new String[]{OpenableColumns.SIZE},null,null,null)){
            if(c!=null&&c.moveToFirst()&&!c.isNull(0))return c.getLong(0);
        }catch(RuntimeException ignored){}
        return -1;
    }
    File importPdf(Uri source)throws IOException {
        if(reportedSize(source)>MAX_INPUT)throw new InputTooLarge();
        File work=temp();
        try{
            try(InputStream in=resolver.openInputStream(source);OutputStream out=new FileOutputStream(work)){
                if(in==null)throw new IOException("File not readable");
                transfer(in,out,MAX_INPUT);
            }
            if(pageCount(work)<1)throw new LockedOrUnreadable();
            return publish(work,name(source));
        }finally{work.delete();}
    }
    void export(File from,Uri to)throws IOException {
        try(InputStream in=new FileInputStream(from);OutputStream out=resolver.openOutputStream(to,"wt")){
            if(out==null)throw new IOException("Destination not writable");
            transfer(in,out,MAX_INPUT);
        }
    }
    private static void transfer(InputStream in,OutputStream out,long limit)throws IOException {
        byte[] b=new byte[32*1024]; long sum=0; int n;
        while((n=in.read(b))!=-1){sum+=n;if(sum>limit)throw new InputTooLarge();out.write(b,0,n);}
    }
    static PdfRenderer open(File file)throws IOException {
        ParcelFileDescriptor fd=ParcelFileDescriptor.open(file,ParcelFileDescriptor.MODE_READ_ONLY);
        try{return new PdfRenderer(fd);}
        catch(SecurityException|IllegalArgumentException e){fd.close();throw new LockedOrUnreadable();}
        catch(IOException e){fd.close();throw new LockedOrUnreadable();}
        catch(RuntimeException e){fd.close();throw e;}
    }
    static int pageCount(File f)throws IOException {
        try(PdfRenderer p=open(f)){return p.getPageCount();}
    }
    static Bitmap preview(File file,int index,int max)throws IOException {
        try(PdfRenderer renderer=open(file);PdfRenderer.Page page=renderer.openPage(index)){
            return render(page,max);
        }
    }
    private static Bitmap render(PdfRenderer.Page page,int max){
        float f=(float)max/Math.max(page.getWidth(),page.getHeight());
        Bitmap b=Bitmap.createBitmap(Math.max(1,Math.round(page.getWidth()*f)),Math.max(1,Math.round(page.getHeight()*f)),Bitmap.Config.ARGB_8888);
        b.eraseColor(Tokens.PAGE_WHITE);
        page.render(b,null,null,PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY);
        return b;
    }
    private Bitmap photo(Uri uri)throws IOException {
        BitmapFactory.Options options=new BitmapFactory.Options();options.inJustDecodeBounds=true;
        try(InputStream in=resolver.openInputStream(uri)){BitmapFactory.decodeStream(in,null,options);}
        if(options.outWidth<1||options.outHeight<1)throw new IOException("Not a supported image");
        options.inSampleSize=1;
        while(Math.max(options.outWidth,options.outHeight)/options.inSampleSize>2200)options.inSampleSize*=2;
        options.inJustDecodeBounds=false;
        Bitmap b;
        try(InputStream in=resolver.openInputStream(uri)){b=BitmapFactory.decodeStream(in,null,options);}
        if(b==null)throw new IOException("Not a supported image");
        int rotation=0;boolean flipped=false;
        try(InputStream in=resolver.openInputStream(uri)){
            if(in!=null){ExifInterface exif=new ExifInterface(in);rotation=exif.getRotationDegrees();flipped=exif.isFlipped();}
        }catch(IOException ignored){}
        if(rotation==0&&!flipped)return b;
        Matrix matrix=new Matrix();if(flipped)matrix.preScale(-1,1);matrix.postRotate(rotation);
        Bitmap upright=Bitmap.createBitmap(b,0,0,b.getWidth(),b.getHeight(),matrix,true);
        if(upright!=b)b.recycle();
        return upright;
    }
    File photos(List<Uri> uris,String title)throws IOException {
        if(uris.isEmpty()||uris.size()>MAX_PAGES)throw new InputTooLarge();
        File work=temp();
        try{
            try(JpegPdf pdf=new JpegPdf(new BufferedOutputStream(new FileOutputStream(work)))){
                for(Uri u:uris){
                    Bitmap b=photo(u);
                    try{
                        boolean land=b.getWidth()>b.getHeight();
                        pdf.page(jpeg(b,90),b.getWidth(),b.getHeight(),land?842:595,land?595:842,.95f);
                    }finally{b.recycle();}
                }
                pdf.finish();
            }
            return publish(work,title);
        }finally{work.delete();}
    }
    Result compress(File original,long target,BooleanSupplier canceled)throws IOException {
        File best=null;
        try(PdfRenderer renderer=open(original)){
            int pages=renderer.getPageCount();
            if(pages<1)throw new LockedOrUnreadable();
            if(pages>MAX_PAGES)throw new InputTooLarge();
            int[][] modes={{1500,82},{1280,72},{1040,60},{820,48}};
            for(int[] mode:modes){
                checkCanceled(canceled);
                File trial=temp();
                boolean success=false;
                try(JpegPdf pdf=new JpegPdf(new BufferedOutputStream(new FileOutputStream(trial)))){
                    for(int i=0;i<pages;i++){
                        checkCanceled(canceled);
                        try(PdfRenderer.Page page=renderer.openPage(i)){
                            Bitmap b=render(page,mode[0]);
                            try {pdf.page(jpeg(b,mode[1]),b.getWidth(),b.getHeight(),page.getWidth(),page.getHeight(),1f);}
                            finally {b.recycle();}
                        }
                    }
                    pdf.finish();success=true;
                }finally{if(!success)trial.delete();}
                if(best==null||trial.length()<best.length()){
                    if(best!=null)best.delete();best=trial;
                }else trial.delete();
                if(best.length()<=target&&best.length()<original.length())break;
            }
            checkCanceled(canceled);
            Result result=new Result(best,original.length(),target);
            best=null;
            return result;
        }finally {if(best!=null)best.delete();}
    }
    private static void checkCanceled(BooleanSupplier canceled)throws InterruptedIOException {
        if(canceled.getAsBoolean()||Thread.currentThread().isInterrupted())throw new InterruptedIOException();
    }
    private static byte[] jpeg(Bitmap b,int quality)throws IOException {
        ByteArrayOutputStream out=new ByteArrayOutputStream();
        Bitmap source=b;
        if(b.hasAlpha()){
            source=Bitmap.createBitmap(b.getWidth(),b.getHeight(),Bitmap.Config.ARGB_8888);
            Canvas canvas=new Canvas(source);canvas.drawColor(Tokens.PAGE_WHITE);canvas.drawBitmap(b,0,0,null);
        }
        try { if(!source.compress(Bitmap.CompressFormat.JPEG,quality,out))throw new IOException("JPEG encoding failed");return out.toByteArray(); }
        finally{if(source!=b)source.recycle();}
    }
}
