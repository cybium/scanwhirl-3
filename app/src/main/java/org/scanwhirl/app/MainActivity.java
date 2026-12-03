package org.scanwhirl.app;

import android.app.*;
import android.content.*;
import android.content.res.Configuration;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.text.*;
import android.text.InputType;
import android.view.*;
import android.view.inputmethod.InputMethodManager;
import android.widget.*;
import androidx.activity.ComponentActivity;
import androidx.activity.OnBackPressedCallback;
import androidx.core.content.FileProvider;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;

import java.io.*;
import java.text.DateFormat;
import java.text.NumberFormat;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.BooleanSupplier;

public class MainActivity extends ComponentActivity {
    private static final int PICK_PDF=1,PICK_IMAGES=2,TAKE_PHOTO=3,SAVE=4;
    private final ExecutorService io=Executors.newSingleThreadExecutor();
    private enum Screen{LIBRARY,TOOLS,DETAIL,COMPRESS,RESULT}
    private Screen route=Screen.LIBRARY, detailBack=Screen.LIBRARY;
    private Documents docs;
    private LinearLayout root,body,bar;
    private File selected, capture, exportFrom, savedResult;
    private Documents.Result result;
    private int page=0,pages=1;
    private boolean dark,busy;
    private String search="", target="";
    private int ink, muted, bg, paper, stroke, accent, onAccent, mint, mintInk;
    private int renderId=0;
    private final OnBackPressedCallback routeBack=new OnBackPressedCallback(false){
        @Override public void handleOnBackPressed(){back();}
    };
    interface Job<T>{T run() throws Exception;}
    interface CancelableJob<T>{T run(BooleanSupplier canceled) throws Exception;}
    interface Done<T>{void show(T result);}

    @Override public void onCreate(Bundle b){
        super.onCreate(b);
        getOnBackPressedDispatcher().addCallback(this,routeBack);
        docs=new Documents(this);
        dark=getPreferences(MODE_PRIVATE).getBoolean("dark",
                (getResources().getConfiguration().uiMode&Configuration.UI_MODE_NIGHT_MASK)==Configuration.UI_MODE_NIGHT_YES);
        if(b!=null){
            capture=restoreFile(b,"capture",new File(getCacheDir(),"capture"));
            exportFrom=restoreFile(b,"export",docs.root);
            selected=restoreFile(b,"selected",docs.root);
            search=b.getString("query","");
            page=b.getInt("page",0);
            if(selected!=null)route=Screen.DETAIL;
        }
        render();
    }
    private File restoreFile(Bundle b,String key,File dir){String s=b.getString(key);if(s==null||s.contains(File.separator)||s.equals(".")||s.equals(".."))return null;File f=new File(dir,s);return f.isFile()?f:null;}
    @Override protected void onSaveInstanceState(Bundle b){
        super.onSaveInstanceState(b); if(capture!=null)b.putString("capture",capture.getName());
        if(exportFrom!=null)b.putString("export",exportFrom.getName()); if(selected!=null)b.putString("selected",selected.getName());
        b.putString("query",search);b.putInt("page",page);
    }
    @Override public void onConfigurationChanged(Configuration c){super.onConfigurationChanged(c);render();}
    @Override protected void onDestroy(){io.shutdownNow(); if(result!=null&&result.file.exists())result.file.delete(); super.onDestroy();}
    private int dp(float n){return Math.round(n*getResources().getDisplayMetrics().density);}
    private int color(String h){return Color.parseColor(h);}
    private void palette(){
        bg=color(dark?"#0E1718":"#F3F6F3");paper=color(dark?"#172426":"#FFFFFF");
        ink=color(dark?"#EEF7F4":"#142925");muted=color(dark?"#A9BFBA":"#45615A");stroke=color(dark?"#38514C":"#CDDCD4");
        accent=color(dark?"#8CE7D2":"#10675B");onAccent=color(dark?"#072D26":"#FFFFFF");mint=color(dark?"#21403A":"#DDF1E8");
        mintInk=color(dark?"#C8F5E8":"#1F5245");
    }
    private GradientDrawable shape(int fill,int border,int radius){
        GradientDrawable d=new GradientDrawable();d.setColor(fill);d.setCornerRadius(dp(radius));if(border!=0)d.setStroke(dp(1),border);return d;
    }
    private LinearLayout stack(){LinearLayout a=new LinearLayout(this);a.setOrientation(LinearLayout.VERTICAL);return a;}
    private LinearLayout row(){LinearLayout a=new LinearLayout(this);a.setOrientation(LinearLayout.HORIZONTAL);a.setGravity(Gravity.CENTER_VERTICAL);return a;}
    private TextView text(String s,int sp,int color,boolean bold){
        TextView t=new TextView(this);t.setText(s);t.setTextSize(sp);t.setTextColor(color);
        t.setTypeface(Typeface.create("sans-serif",bold?Typeface.BOLD:Typeface.NORMAL));
        t.setIncludeFontPadding(false);t.setLineSpacing(dp(2),1f);return t;
    }
    private void add(LinearLayout p,View v,int top){
        LinearLayout.LayoutParams l=new LinearLayout.LayoutParams(-1,-2);l.topMargin=dp(top);p.addView(v,l);
    }
    private void grow(LinearLayout p,View v){p.addView(v,new LinearLayout.LayoutParams(0,-2,1));}
    private TextView button(String s,boolean primary,Runnable callback){
        TextView b=text(s,15,primary?onAccent:accent,true);b.setGravity(Gravity.CENTER);b.setMinHeight(dp(48));
        b.setPadding(dp(12),dp(9),dp(12),dp(9));b.setBackground(shape(primary?accent:mint,0,14));
        action(b,callback);return b;
    }
    private void action(View v,Runnable r){
        v.setClickable(true);v.setFocusable(true);v.setOnClickListener(x->r.run());
        v.setAccessibilityDelegate(new View.AccessibilityDelegate(){
            @Override public void onInitializeAccessibilityNodeInfo(View host,android.view.accessibility.AccessibilityNodeInfo info){
                super.onInitializeAccessibilityNodeInfo(host,info);info.setClassName(android.widget.Button.class.getName());
            }
        });
    }
    private void render(){
        routeBack.setEnabled(route!=Screen.LIBRARY);renderId++;palette();root=stack();root.setBackgroundColor(bg);root.setFocusableInTouchMode(true);
        setContentView(root);
        ViewCompat.setOnApplyWindowInsetsListener(root,(v,i)->{
            Insets b=i.getInsets(WindowInsetsCompat.Type.systemBars()|WindowInsetsCompat.Type.displayCutout());
            int bottom=Math.max(b.bottom,i.getInsets(WindowInsetsCompat.Type.ime()).bottom);
            v.setPadding(b.left,b.top,b.right,bottom);return WindowInsetsCompat.CONSUMED;
        });
        ViewCompat.requestApplyInsets(root);
        WindowCompat.getInsetsController(getWindow(),root).setAppearanceLightStatusBars(!dark);
        WindowCompat.getInsetsController(getWindow(),root).setAppearanceLightNavigationBars(!dark);
        LinearLayout header=row();header.setPadding(dp(18),dp(5),dp(16),dp(1));
        if(route!=Screen.LIBRARY&&route!=Screen.TOOLS){
            TextView back=button("‹",false,this::back); back.setMinWidth(dp(48));back.setContentDescription("Back");header.addView(back);
        }
        TextView word=text(route==Screen.LIBRARY||route==Screen.TOOLS?"SCANWHIRL":route==Screen.DETAIL?"PDF":"COMPRESS PDF",12,accent,true);
        word.setLetterSpacing(.10f);word.setPadding(dp(route==Screen.LIBRARY||route==Screen.TOOLS?0:12),0,0,0);grow(header,word);
        TextView theme=button(dark?"Light":"Dark",false,()->{dark=!dark;getPreferences(MODE_PRIVATE).edit().putBoolean("dark",dark).apply();render();});
        theme.setContentDescription(dark?"Switch to light theme":"Switch to dark theme");header.addView(theme);
        if(route==Screen.DETAIL){
            TextView more=button("⋯",false,this::detailsMenu);
            more.setContentDescription("More actions");more.setMinWidth(dp(48));more.setTextSize(19);
            LinearLayout.LayoutParams right=new LinearLayout.LayoutParams(-2,-2);right.setMarginStart(dp(7));header.addView(more,right);
        }
        add(root,header,0);
        ScrollView sc=new ScrollView(this);sc.setFillViewport(false);sc.setClipToPadding(false);
        root.addView(sc,new LinearLayout.LayoutParams(-1,0,1));body=stack();body.setPadding(dp(18),dp(8),dp(18),dp(20));sc.addView(body);
        bar=stack();bar.setPadding(dp(14),dp(8),dp(14),dp(9));bar.setBackground(shape(paper,stroke,0));add(root,bar,0);
        switch(route){
            case LIBRARY: library(); break;
            case TOOLS: tools(); break;
            case DETAIL: detail(); break;
            case COMPRESS: compress(); break;
            case RESULT: result(); break;
        }
        root.requestFocus();
    }
    private void heading(String title,String subtitle){
        TextView h=text(title,30,ink,true);h.setLetterSpacing(-.035f);add(body,h,0);
        add(body,text(subtitle,15,muted,false),8);
    }
    private LinearLayout card(String fill){
        LinearLayout l=stack();l.setPadding(dp(15),dp(14),dp(15),dp(14));l.setBackground(shape(fill==null?paper:color(fill),stroke,18));return l;
    }
    private void nav(){
        LinearLayout nav=row();
        TextView lib=button("Library",false,()->go(Screen.LIBRARY));lib.setSelected(route==Screen.LIBRARY);grow(nav,lib);
        TextView scan=button("Scan",true,this::capture);LinearLayout.LayoutParams middle=new LinearLayout.LayoutParams(0,-2,1);middle.setMargins(dp(7),0,dp(7),0);nav.addView(scan,middle);
        TextView tool=button("Tools",false,()->go(Screen.TOOLS));tool.setSelected(route==Screen.TOOLS);grow(nav,tool);
        for(TextView tab:new TextView[]{lib,scan,tool}){tab.setTextSize(13);tab.setPadding(dp(6),dp(9),dp(6),dp(9));}
        if(route==Screen.LIBRARY)lib.setTextColor(ink);if(route==Screen.TOOLS)tool.setTextColor(ink);
        add(bar,nav,0);
    }
    private void go(Screen next){hideKeyboard();route=next;render();}
    private void hideKeyboard(){((InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(root.getWindowToken(),0);}
    private void library(){
        heading("Your documents","Scan paper, import files, and keep them on this phone.");
        EditText filter=new EditText(this);filter.setSingleLine(true);filter.setTextSize(16);filter.setTextColor(ink);filter.setHintTextColor(muted);
        filter.setHint("Search documents");filter.setContentDescription("Search documents");filter.setText(search);
        filter.setPadding(dp(14),dp(10),dp(14),dp(10));filter.setMinHeight(dp(50));filter.setBackground(shape(paper,stroke,14));add(body,filter,17);
        LinearLayout intake=row();spacePair(intake,button("Import PDF",false,this::pickPdf),button("Photos to PDF",false,this::pickImages));add(body,intake,11);
        LinearLayout label=row();grow(label,text("Recent files",18,ink,true));TextView count=text("",13,muted,false);label.addView(count);add(body,label,24);
        LinearLayout list=stack();add(body,list,8);
        List<File> files=docs.list();fill(list,count,files);
        filter.addTextChangedListener(new TextWatcher(){
            public void beforeTextChanged(CharSequence s,int a,int c,int f){}
            public void onTextChanged(CharSequence s,int a,int b,int c){search=s.toString();fill(list,count,files);}
            public void afterTextChanged(Editable e){}
        });
        nav();
    }
    private void spacePair(LinearLayout row,View a,View b){
        grow(row,a);Space gap=new Space(this);row.addView(gap,new LinearLayout.LayoutParams(dp(8),1));grow(row,b);
    }
    private void fill(LinearLayout list,TextView count,List<File> files){
        list.removeAllViews();String q=search.trim().toLowerCase(Locale.ROOT);int matches=0;
        for(File f:files){
            if(!Documents.title(f).toLowerCase(Locale.ROOT).contains(q))continue;
            matches++;
            if(matches>60)continue;
            LinearLayout r=row();r.setMinimumHeight(dp(66));r.setPadding(dp(11),dp(9),dp(10),dp(9));r.setBackground(shape(paper,stroke,13));
            TextView badge=text("PDF",11,mintInk,true);badge.setGravity(Gravity.CENTER);badge.setBackground(shape(mint,0,9));r.addView(badge,new LinearLayout.LayoutParams(dp(42),dp(43)));
            LinearLayout names=stack();names.setPadding(dp(11),0,dp(6),0);
            add(names,text(Documents.title(f),16,ink,true),0);
            add(names,text(size(f.length())+"  ·  "+DateFormat.getDateInstance(DateFormat.MEDIUM).format(new Date(f.lastModified())),13,muted,false),5);
            grow(r,names);r.addView(text("›",22,accent,false));action(r,()->open(f,Screen.LIBRARY));add(list,r,7);
        }
        count.setText(matches+" "+(matches==1?"PDF":"PDFs"));
        if(matches>60)add(list,text("Showing the newest 60. Search to find older files.",14,muted,false),14);
        if(matches==0){
            LinearLayout empty=card(null);add(empty,text(q.isEmpty()?"Start with a scan":"No matching documents",17,ink,true),0);
            add(empty,text(q.isEmpty()?"Use Scan below, or import a PDF you already have.":"Try a different name.",14,muted,false),8);add(list,empty,7);
        }
    }
    private void tools(){
        heading("Tools","Start with the job you need to do.");
        toolCard("Compress a PDF","Make a smaller copy for an upload or email.",()->chooseDocument(true));
        toolCard("Photos to PDF","Combine selected photos into one PDF.",this::pickImages);
        toolCard("Scan a page","Photograph a page and save it to your Library.",this::capture);
        toolCard("Import a PDF","Keep an existing PDF intact.",this::pickPdf);
        nav();
    }
    private void toolCard(String title,String sub,Runnable task){
        LinearLayout c=card(null);
        add(c,text(title,18,ink,true),0);add(c,text(sub,14,muted,false),7);action(c,task);add(body,c,12);
    }
    private void chooseDocument(boolean compression){
        List<File> files=docs.list();
        if(files.isEmpty()){message("Add a PDF first","Import one from your phone, then return to Compress.");return;}
        String[] list=files.stream().map(Documents::title).toArray(String[]::new);
        new AlertDialog.Builder(this,dialogTheme()).setTitle("Choose a PDF").setItems(list,(a,b)->{
            if(compression){selected=files.get(b);detailBack=Screen.TOOLS;target="";go(Screen.COMPRESS);}else open(files.get(b),route);
        }).setNegativeButton("Cancel",null).show();
    }
    private void open(File f,Screen from){selected=f;detailBack=from;page=0;pages=1;go(Screen.DETAIL);}
    private void detail(){
        if(selected==null||!selected.isFile()){selected=null;go(Screen.LIBRARY);return;}
        File file=selected;
        boolean wide=getResources().getConfiguration().orientation==Configuration.ORIENTATION_LANDSCAPE;
        LinearLayout titleBlock=stack();
        TextView documentTitle=text(Documents.title(file),wide?24:28,ink,true);
        documentTitle.setLetterSpacing(-.03f);add(titleBlock,documentTitle,0);
        add(titleBlock,text(size(file.length())+" · In your Library",14,muted,false),6);
        ImageView preview=image("PDF page preview");preview.setScaleType(ImageView.ScaleType.FIT_CENTER);
        LinearLayout frame=card(null);
        int height=getResources().getConfiguration().screenHeightDp;
        int previewHeight=wide?Math.max(92,Math.min(300,height-192)):Math.max(200,Math.min(400,height-374));
        frame.setPadding(dp(10),dp(9),dp(10),dp(9));
        FrameLayout imageStage=new FrameLayout(this);
        imageStage.addView(preview,new FrameLayout.LayoutParams(-1,-1));
        TextView loading=text("Opening pageâ€¦",14,muted,false);
        loading.setGravity(Gravity.CENTER);
        imageStage.addView(loading,new FrameLayout.LayoutParams(-1,-1));
        frame.addView(imageStage,new LinearLayout.LayoutParams(-1,dp(previewHeight)));
        if(wide){
            LinearLayout split=row();split.setGravity(Gravity.TOP);
            titleBlock.setPadding(0,dp(4),dp(16),0);
            split.addView(titleBlock,new LinearLayout.LayoutParams(0,-2,2));
            split.addView(frame,new LinearLayout.LayoutParams(0,-2,3));
            add(body,split,0);
        }else{add(body,titleBlock,0);add(body,frame,12);}
        TextView index=text("",14,muted,true);index.setGravity(Gravity.CENTER);
        LinearLayout nav=row();TextView previous=button(wide?"Prev":"Previous",false,()->{if(page>0){page--;render();}});
        TextView next=button("Next",false,()->{if(page+1<pages){page++;render();}});
        previous.setContentDescription("Previous page");
        next.setContentDescription("Next page");
        previous.setEnabled(false);next.setEnabled(false);
        previous.setAlpha(.42f);next.setAlpha(.42f);
        grow(nav,previous);grow(nav,index);grow(nav,next);if(wide)add(titleBlock,nav,8);else add(body,nav,10);
        TextView fallback=text("",14,muted,false);add(body,fallback,5);
        int generation=renderId, wanted=page;
        io.execute(()->{
            try{
                int total=Documents.pageCount(file);int n=Math.min(wanted,total-1);
                Bitmap bm=Documents.preview(file,n,1400);
                runOnUiThread(()->{if(generation==renderId&&!isFinishing()){
                    pages=total;page=n;loading.setVisibility(View.GONE);preview.setImageBitmap(bm);preview.setContentDescription("PDF page "+(n+1)+" of "+total);
                    index.setText((n+1)+" / "+total);showPageButtons(previous,next,total,n);
                }else bm.recycle();});
            }catch(Exception e){runOnUiThread(()->{if(generation==renderId){
                imageStage.setVisibility(View.GONE);index.setVisibility(View.GONE);previous.setVisibility(View.GONE);next.setVisibility(View.GONE);
                fallback.setText("This PDF could not be previewed. The original is unchanged.");}});}
        });
        LinearLayout actions=row();spacePair(actions,button("Save a copy",false,()->export(file)),button("Share PDF",true,()->share(file)));add(bar,actions,0);
    }
    private void showPageButtons(View p,View n,int total,int index){
        p.setEnabled(index>0);n.setEnabled(index+1<total);
        p.setAlpha(index>0?1f:.42f);n.setAlpha(index+1<total?1f:.42f);
        if(total<2){p.setVisibility(View.INVISIBLE);n.setVisibility(View.INVISIBLE);}
    }
    private ImageView image(String label){ImageView i=new ImageView(this);i.setContentDescription(label);i.setAdjustViewBounds(true);return i;}
    private void detailsMenu(){
        File f=selected;
        new AlertDialog.Builder(this,dialogTheme()).setTitle("Document actions").setItems(new String[]{"Compress PDF","Delete from Library"},(d,i)->{
            if(i==0){target="";go(Screen.COMPRESS);return;}
            new AlertDialog.Builder(this,dialogTheme()).setTitle("Delete this PDF?").setMessage("This removes the Library copy. Copies saved elsewhere are not affected.")
                .setNegativeButton("Keep file",null).setPositiveButton("Delete",(a,b)->{
                    if(f.delete()){selected=null;go(Screen.LIBRARY);}else message("Couldn’t delete PDF","The file has not changed.");
                }).show();
        }).setNegativeButton("Cancel",null).show();
    }
    private void compress(){
        if(selected==null){go(Screen.TOOLS);return;}
        heading("Compress PDF","Try a smaller copy. Your original stays as it is.");
        LinearLayout source=card(null);add(source,text(Documents.title(selected),17,ink,true),0);add(source,text("Original · "+size(selected.length()),14,muted,false),7);add(body,source,15);
        add(body,text("Target size (KB)",15,ink,true),18);
        EditText field=new EditText(this);field.setText(target);field.setSingleLine();field.setInputType(InputType.TYPE_CLASS_NUMBER);
        field.setContentDescription("Target size in kilobytes");field.setHint("e.g. 500");field.setTextColor(ink);field.setHintTextColor(muted);
        field.setPadding(dp(14),dp(11),dp(14),dp(11));field.setBackground(shape(paper,stroke,13));add(body,field,8);
        TextView error=text("",14,color(dark?"#ffb4a9":"#9d291f"),true);
        error.setVisibility(View.GONE);
        error.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        add(body,error,8);
        field.addTextChangedListener(new TextWatcher(){
            public void beforeTextChanged(CharSequence s,int start,int count,int after){}
            public void onTextChanged(CharSequence s,int start,int before,int count){error.setVisibility(View.GONE);}
            public void afterTextChanged(Editable s){}
        });
        add(body,text("The copy is image-only. Searchable text, links and forms aren’t carried over. Check readability before keeping it.",14,muted,false),13);
        add(bar,button("Find a smaller copy",true,()->{
            target=field.getText().toString().trim(); long kb;
            try{kb=Long.parseLong(target);if(kb<1||kb>150000)throw new NumberFormatException();}
            catch(NumberFormatException e){hideKeyboard();error.setText("Enter a whole number from 1 to 150,000.");error.setVisibility(View.VISIBLE);return;}
            File original=selected;long bytes=kb*1000;
            if(bytes>=original.length()){hideKeyboard();error.setText("Your original already fits this target.");error.setVisibility(View.VISIBLE);return;}
            hideKeyboard();
            runCancelable("Making a smaller copy…",canceled->docs.compress(original,bytes,canceled),
                    r->{dropResult();result=r;savedResult=null;go(Screen.RESULT);},true);
        }),0);
    }
    private void result(){
        if(result==null||selected==null){go(Screen.COMPRESS);return;}
        Documents.Result r=result;boolean smaller=r.smaller(),hit=r.reached(),saved=savedResult!=null;
        heading(saved?"Saved to Library":hit?"Target reached":smaller?"Above target":"No smaller copy",saved?"Original kept.":smaller?"Compare previews before saving.":"The original is still the smaller or equal option.");
        LinearLayout metrics=card(null);
        add(metrics,text(size(r.original)+(smaller?"  →  "+size(r.file.length()):""),23,ink,true),0);
        add(metrics,text("Target "+size(r.target)+(smaller&&!hit?" · "+size(r.file.length()-r.target)+" over":""),14,muted,false),7);
        add(metrics,text(saved?Documents.title(savedResult):"Not saved yet",14,accent,true),10);add(body,metrics,12);
        if(smaller){
            add(body,text("Compare page 1",17,ink,true),17);
            LinearLayout compare=row();
            spacePair(compare,compareTile("Original",selected),compareTile("Smaller copy",r.file));add(body,compare,8);
            add(body,text("Tap a page to inspect it at full size.",14,muted,false),9);
        }
        if(saved){
            File f=savedResult;
            LinearLayout actions=row();spacePair(actions,button("Open PDF",false,()->{dropResult();open(f,Screen.LIBRARY);}),button("Share PDF",true,()->share(f)));add(bar,actions,0);
        }else{
            if(smaller)add(bar,button("Keep this copy",true,()->{
                File from=r.file;String name=Documents.title(selected)+" (compressed)";
                run("Saving a copy…",()->docs.publish(from,name),f->{savedResult=f;render();});
            }),0);
            add(bar,button(smaller?"Try another size":"Back to settings",!smaller,()->{dropResult();go(Screen.COMPRESS);}),smaller?7:0);
        }
    }
    private LinearLayout compareTile(String label,File f){
        LinearLayout tile=card(null);TextView t=text(label,14,ink,true);t.setGravity(Gravity.CENTER);add(tile,t,0);
        ImageView image=image(label+" page 1");image.setScaleType(ImageView.ScaleType.FIT_CENTER);LinearLayout.LayoutParams a=new LinearLayout.LayoutParams(-1,dp(getResources().getConfiguration().screenHeightDp<680?96:124));a.topMargin=dp(8);tile.addView(image,a);
        int generation=renderId;
        io.execute(()->{try{Bitmap b=Documents.preview(f,0,420);runOnUiThread(()->{if(generation==renderId&&!isFinishing())image.setImageBitmap(b);else b.recycle();});}
            catch(Exception e){runOnUiThread(()->{if(generation==renderId)image.setContentDescription(label+" unavailable");});}});
        action(tile,()->run("Opening page…",()->Documents.preview(f,0,1700),bm->{
            ImageView full=image(label+" page 1");full.setImageBitmap(bm);full.setScaleType(ImageView.ScaleType.FIT_CENTER);
            AlertDialog dialog=new AlertDialog.Builder(this,dialogTheme()).setTitle(label+" · Page 1").setView(full).setPositiveButton("Close",null).create();
            dialog.setOnDismissListener(d->{full.setImageDrawable(null);bm.recycle();});dialog.show();
        }));
        return tile;
    }
    private void capture(){
        try{
            File dir=new File(getCacheDir(),"capture");if(!dir.isDirectory()&&!dir.mkdirs())throw new IOException("Camera cache");
            capture=File.createTempFile("page-",".jpg",dir);Uri uri=uri(capture);
            Intent i=new Intent(MediaStore.ACTION_IMAGE_CAPTURE).putExtra(MediaStore.EXTRA_OUTPUT,uri);
            i.setClipData(ClipData.newRawUri("ScanWhirl page",uri));i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
            startActivityForResult(i,TAKE_PHOTO);
        }catch(ActivityNotFoundException|IOException e){if(capture!=null)capture.delete();capture=null;message("Camera not available","Use Photos to PDF to choose an existing image.");}
    }
    private void pickPdf(){ Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("application/pdf");i.addCategory(Intent.CATEGORY_OPENABLE);tryActivity(i,PICK_PDF); }
    private void pickImages(){ Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("image/*").putExtra(Intent.EXTRA_ALLOW_MULTIPLE,true);i.addCategory(Intent.CATEGORY_OPENABLE);tryActivity(i,PICK_IMAGES); }
    private void export(File f){
        exportFrom=f;Intent i=new Intent(Intent.ACTION_CREATE_DOCUMENT).setType("application/pdf").putExtra(Intent.EXTRA_TITLE,f.getName());
        i.addCategory(Intent.CATEGORY_OPENABLE);tryActivity(i,SAVE);
    }
    private void tryActivity(Intent i,int code){try{startActivityForResult(i,code);}catch(ActivityNotFoundException e){message("File picker not available","This phone doesn’t have an app for that action.");}}
    private Uri uri(File f){return FileProvider.getUriForFile(this,getPackageName()+".files",f);}
    private void share(File file){
        Uri u=uri(file); Intent i=new Intent(Intent.ACTION_SEND).setType("application/pdf").putExtra(Intent.EXTRA_STREAM,u);
        i.setClipData(ClipData.newRawUri(file.getName(),u));i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);startActivity(Intent.createChooser(i,"Share PDF"));
    }
    private String newName(String prefix){return prefix+" "+new java.text.SimpleDateFormat("yyyy-MM-dd HHmm",Locale.ROOT).format(new Date());}
    @Override protected void onActivityResult(int code,int rc,Intent data){
        super.onActivityResult(code,rc,data);
        if(code==TAKE_PHOTO){
            File f=capture;capture=null;if(f==null)return;
            if(rc!=RESULT_OK||f.length()==0){f.delete();if(rc==RESULT_OK)message("No photo saved","Try the camera again.");return;}
            run("Creating a PDF…",()->{try{return docs.photos(Collections.singletonList(uri(f)),newName("Scan"));}finally{f.delete();}},out->open(out,Screen.LIBRARY));
        }else if(code==SAVE){
            File f=exportFrom;exportFrom=null;
            if(rc==RESULT_OK&&data!=null&&data.getData()!=null&&f!=null){
                Uri u=data.getData();run("Saving a copy…",()->{docs.export(f,u);return f;},out->Toast.makeText(this,"PDF saved to the selected location",Toast.LENGTH_SHORT).show());
            }
        }else if(rc==RESULT_OK&&data!=null){
            if(code==PICK_PDF&&data.getData()!=null){Uri u=data.getData();run("Importing PDF…",()->docs.importPdf(u),f->open(f,Screen.LIBRARY));}
            if(code==PICK_IMAGES){
                List<Uri> uris=new ArrayList<>();ClipData items=data.getClipData();
                if(items!=null){for(int n=0;n<items.getItemCount();n++)if(items.getItemAt(n).getUri()!=null)uris.add(items.getItemAt(n).getUri());}
                else if(data.getData()!=null)uris.add(data.getData());
                if(!uris.isEmpty())run("Creating a PDF…",()->docs.photos(uris,newName("Photos")),f->open(f,Screen.LIBRARY));
            }
        }
    }
    private <T> void run(String title,Job<T> worker,Done<T> done){
        runCancelable(title,canceled->worker.run(),done,false);
    }
    private <T> void runCancelable(String title,CancelableJob<T> worker,Done<T> done,boolean canCancel){
        if(busy)return;busy=true;
        AtomicBoolean canceled=new AtomicBoolean();
        ProgressDialog progress=new ProgressDialog(this,dialogTheme());progress.setMessage(title);progress.setCancelable(false);
        if(canCancel){
            progress.setButton(DialogInterface.BUTTON_NEGATIVE,"Cancel",(dialog,which)->{});
            progress.setOnShowListener(ignored->progress.getButton(DialogInterface.BUTTON_NEGATIVE).setOnClickListener(v->{
                canceled.set(true);v.setEnabled(false);progress.setMessage("Stopping after this page…");
            }));
        }
        progress.show();
        io.execute(()->{
            T value=null;Exception error=null;
            try{value=worker.run(canceled::get);}catch(Exception e){error=e;}
            T val=value;Exception failure=error;
            runOnUiThread(()->{
                if(isFinishing()||isDestroyed()){if(val instanceof Documents.Result)((Documents.Result)val).file.delete();return;}
                progress.dismiss();busy=false;
                if(canceled.get()){
                    if(val instanceof Documents.Result)((Documents.Result)val).file.delete();
                    return;
                }
                if(failure==null){done.show(val);return;}
                if(failure instanceof Documents.InputTooLarge)message("File is too large","Try a PDF under 150 MB or work with up to 50 pages at a time.");
                else if(failure instanceof Documents.LockedOrUnreadable)message("Couldn’t read this PDF","It may be locked or damaged. Your original is unchanged.");
                else message("Couldn’t finish","Check the file and available space, then try again. Your original is unchanged.");
            });
        });
    }
    private int dialogTheme(){return dark?android.R.style.Theme_Material_Dialog_Alert:android.R.style.Theme_Material_Light_Dialog_Alert;}
    private void message(String title,String body){new AlertDialog.Builder(this,dialogTheme()).setTitle(title).setMessage(body).setPositiveButton("OK",null).show();}
    static String size(long bytes){
        NumberFormat n=NumberFormat.getNumberInstance(Locale.getDefault());n.setMaximumFractionDigits(1);
        if(bytes>=1_000_000)return n.format(bytes/1_000_000d)+" MB";
        if(bytes>=1000)return n.format(bytes/1000d)+" KB";
        return n.format(bytes)+" B";
    }
    private void dropResult(){if(result!=null)result.file.delete();result=null;savedResult=null;}
    private void back(){
        if(busy)return;
        switch(route){
            case RESULT: dropResult();go(Screen.COMPRESS);break;
            case COMPRESS: go(detailBack==Screen.TOOLS?Screen.TOOLS:Screen.DETAIL);break;
            case DETAIL: selected=null;go(detailBack);break;
            case TOOLS: go(Screen.LIBRARY);break;
            default: finishAfterTransition();
        }
    }

}
