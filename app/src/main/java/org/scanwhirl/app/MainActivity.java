package org.scanwhirl.app;

import android.app.*;
import android.content.*;
import android.content.res.Configuration;
import android.graphics.Bitmap;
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

import org.scanwhirl.app.ui.AppDialog;
import org.scanwhirl.app.ui.BottomBar;
import org.scanwhirl.app.ui.Buttons;
import org.scanwhirl.app.ui.IconButton;
import org.scanwhirl.app.ui.ListCard;
import org.scanwhirl.app.ui.ProgressOverlay;
import org.scanwhirl.app.ui.SearchField;
import org.scanwhirl.app.ui.Sheet;
import org.scanwhirl.app.ui.Snack;
import org.scanwhirl.app.ui.TextField;
import org.scanwhirl.app.ui.Theme;
import org.scanwhirl.app.ui.ToolCard;
import org.scanwhirl.app.ui.TopBar;
import org.scanwhirl.app.ui.Ui;
import org.scanwhirl.app.ui.theme.Palette;
import org.scanwhirl.app.ui.theme.Tokens;

import java.io.*;
import java.text.NumberFormat;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.BooleanSupplier;

public class MainActivity extends ComponentActivity {
    private static final int PICK_PDF=1,PICK_IMAGES=2,TAKE_PHOTO=3,SAVE=4;
    private static final float FULL_PAGE_MAX_HEIGHT_SHARE = 0.6f;
    private final ExecutorService io=Executors.newSingleThreadExecutor();
    private enum Screen{LIBRARY,TOOLS,DETAIL,COMPRESS,RESULT}
    private Screen route=Screen.LIBRARY, detailBack=Screen.LIBRARY;
    private Documents docs;
    private LinearLayout body;
    private View bottomView;
    private LinearLayout.LayoutParams bottomLp;
    private File selected, capture, exportFrom, savedResult;
    private Documents.Result result;
    private int page=0,pages=1;
    private boolean busy;
    private String search="", target="";
    private int renderId=0;
    private final OnBackPressedCallback routeBack=new OnBackPressedCallback(false){
        @Override public void handleOnBackPressed(){back();}
    };
    interface Job<T>{T run() throws Exception;}
    interface CancelableJob<T>{T run(BooleanSupplier canceled) throws Exception;}
    interface Done<T>{void show(T result);}

    @Override public void onCreate(Bundle b){
        super.onCreate(b);
        Theme.init(this);
        getOnBackPressedDispatcher().addCallback(this,routeBack);
        docs=new Documents(this);
        if(b!=null){
            capture=restoreFile(b,"capture",new File(getCacheDir(),"capture"));
            exportFrom=restoreFile(b,"export",docs.root);
            selected=restoreFile(b,"selected",docs.root);
            search=b.getString("query","");
            page=b.getInt("page",0);
            if(selected!=null)route=Screen.DETAIL;
            String savedRoute=b.getString("route");
            if(savedRoute!=null){
                try{route=Screen.valueOf(savedRoute);}catch(IllegalArgumentException ignored){}
            }
        }
        render();
    }
    private File restoreFile(Bundle b,String key,File dir){String s=b.getString(key);if(s==null||s.contains(File.separator)||s.equals(".")||s.equals(".."))return null;File f=new File(dir,s);return f.isFile()?f:null;}
    @Override protected void onSaveInstanceState(Bundle b){
        super.onSaveInstanceState(b); if(capture!=null)b.putString("capture",capture.getName());
        if(exportFrom!=null)b.putString("export",exportFrom.getName()); if(selected!=null)b.putString("selected",selected.getName());
        b.putString("query",search);b.putInt("page",page);b.putString("route",route.name());
    }
    @Override public void onConfigurationChanged(Configuration c){super.onConfigurationChanged(c);render();}
    @Override protected void onDestroy(){io.shutdownNow(); if(result!=null&&result.file.exists())result.file.delete(); super.onDestroy();}

    private void render(){
        if(route==Screen.RESULT&&(result==null||selected==null))route=Screen.COMPRESS;
        if(route==Screen.COMPRESS&&selected==null)route=Screen.TOOLS;
        if(route==Screen.DETAIL&&(selected==null||!selected.isFile())){selected=null;route=Screen.LIBRARY;}
        routeBack.setEnabled(route!=Screen.LIBRARY);
        renderId++;
        bottomView=null;
        bottomLp=null;

        LinearLayout column=new LinearLayout(this);
        column.setOrientation(LinearLayout.VERTICAL);

        ScrollView scroll=new ScrollView(this);
        scroll.setFillViewport(false);
        body=new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        int inset=Ui.px(this, Tokens.DP_INSET);
        body.setPaddingRelative(inset, Ui.px(this, Tokens.DP_SPACE_1), inset, Ui.px(this, Tokens.DP_SPACE_3));
        scroll.addView(body, new ScrollView.LayoutParams(
                ScrollView.LayoutParams.MATCH_PARENT, ScrollView.LayoutParams.WRAP_CONTENT));

        column.addView(header(), new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        column.addView(scroll, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1));

        switch(route){
            case LIBRARY: libraryContent(); break;
            case TOOLS: toolsContent(); break;
            case DETAIL: detailContent(selected); break;
            case COMPRESS: compressContent(selected); break;
            case RESULT: resultContent(); break;
        }

        if(bottomView!=null)column.addView(bottomView, bottomLp);
        Ui.screenRoot(this, column);
    }

    private View header(){
        switch(route){
            case LIBRARY:
            case TOOLS:
                return TopBar.library(this, Theme.logoRes(), getString(R.string.app_name_brand), themeToggle());
            case DETAIL:
                return TopBar.screen(this, Documents.title(selected), this::back,
                        IconButton.plain(this, R.drawable.ic_more, getString(R.string.more_actions), this::openActions));
            case COMPRESS:
                return TopBar.screen(this, getString(R.string.compress_pdf_title), this::back);
            case RESULT:
                return TopBar.screen(this, getString(resultTitleRes()), this::back);
            default:
                return null;
        }
    }

    private IconButton themeToggle(){
        boolean dark=Theme.isDark();
        return IconButton.soft(this, dark?R.drawable.ic_sun:R.drawable.ic_moon,
                getString(dark?R.string.switch_to_light_theme:R.string.switch_to_dark_theme),
                ()->{
                    Theme.setMode(this, Theme.isDark()?Theme.Mode.LIGHT:Theme.Mode.DARK);
                    recreate();
                });
    }

    private LinearLayout horizontal(){
        LinearLayout layout=new LinearLayout(this);
        layout.setOrientation(LinearLayout.HORIZONTAL);
        layout.setGravity(Gravity.CENTER_VERTICAL);
        return layout;
    }

    private LinearLayout vertical(){
        LinearLayout layout=new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        return layout;
    }

    private void add(LinearLayout parent, View child, float topMarginDp){
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.topMargin=Ui.px(this, topMarginDp);
        parent.addView(child, lp);
    }

    private void addWeight(LinearLayout parent, View child, int weight){
        parent.addView(child, new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.MATCH_PARENT, weight));
    }

    private void addGrow(LinearLayout parent, View child, int weight){
        parent.addView(child, new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, weight));
    }

    private void addWeightStartingAt(LinearLayout parent, View child, int weight, float startMarginDp){
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.MATCH_PARENT, weight);
        lp.setMarginStart(Ui.px(this, startMarginDp));
        parent.addView(child, lp);
    }

    private LinearLayout cardBox(){
        Palette p=Theme.palette();
        LinearLayout box=new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        int pad=Ui.px(this, Tokens.DP_SPACE_1_5);
        box.setPaddingRelative(pad, pad, pad, pad);
        box.setBackground(Ui.rounded(this, p.card, p.cardBorder, Tokens.DP_HAIRLINE, Tokens.DP_R2));
        return box;
    }

    private LinearLayout buttonArea(){
        LinearLayout area=new LinearLayout(this);
        area.setOrientation(LinearLayout.VERTICAL);
        int inset=Ui.px(this, Tokens.DP_INSET);
        int pad=Ui.px(this, Tokens.DP_SPACE_1);
        area.setPaddingRelative(inset, pad, inset, pad);
        return area;
    }

    private void setBottom(LinearLayout area){
        bottomView=area;
        bottomLp=new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
    }

    private void bottomNav(int selectedIndex){
        BottomBar bar=new BottomBar(this);
        bar.setItems(
                new BottomBar.Item[]{
                        new BottomBar.Item(R.drawable.ic_folder, getString(R.string.library), ()->go(Screen.LIBRARY))
                },
                new BottomBar.Item[]{
                        new BottomBar.Item(R.drawable.ic_grid, getString(R.string.tools), ()->go(Screen.TOOLS))
                },
                this::capture);
        bar.setScanDescription(getString(R.string.scan));
        bar.select(selectedIndex);
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.setMarginStart(Ui.px(this, Tokens.DP_INSET));
        lp.setMarginEnd(Ui.px(this, Tokens.DP_INSET));
        lp.bottomMargin=Ui.px(this, Tokens.DP_SPACE_1);
        bottomView=bar;
        bottomLp=lp;
    }

    private void go(Screen next){hideKeyboard();route=next;render();}
    private void hideKeyboard(){
        InputMethodManager imm=(InputMethodManager)getSystemService(INPUT_METHOD_SERVICE);
        if(imm!=null)imm.hideSoftInputFromWindow(getWindow().getDecorView().getWindowToken(),0);
    }

    private void libraryContent(){
        SearchField filter=new SearchField(this, getString(R.string.search_documents));
        filter.editText().setContentDescription(getString(R.string.search_documents));
        filter.editText().setText(search);
        add(body, filter, 0);

        LinearLayout intake=horizontal();
        addWeight(intake, Buttons.secondary(this, getString(R.string.import_pdf), 0, this::pickPdf), 1);
        addWeightStartingAt(intake, Buttons.secondary(this, getString(R.string.photos_to_pdf), 0, this::pickImages), 1, Tokens.DP_SPACE_1);
        add(body, intake, Tokens.DP_SPACE_1);

        LinearLayout label=horizontal();
        addGrow(label, Ui.text(this, Ui.Role.SHEET_TITLE, getString(R.string.recent)), 1);
        TextView count=Ui.text(this, Ui.Role.CAPTION, "");
        label.addView(count, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        add(body, label, Tokens.DP_SPACE_3);

        LinearLayout list=vertical();
        add(body, list, Tokens.DP_SPACE_1);

        List<File> files=docs.list();
        fill(list, count, files);
        filter.editText().addTextChangedListener(new TextWatcher(){
            public void beforeTextChanged(CharSequence s,int start,int c,int after){}
            public void onTextChanged(CharSequence s,int start,int before,int c){search=s.toString();fill(list,count,files);}
            public void afterTextChanged(Editable s){}
        });
        bottomNav(0);
    }

    private void fill(LinearLayout list,TextView count,List<File> files){
        list.removeAllViews();
        String q=search.trim().toLowerCase(Locale.ROOT);
        int matches=0;
        for(File f:files){
            if(!Documents.title(f).toLowerCase(Locale.ROOT).contains(q))continue;
            matches++;
            if(matches>60)continue;
            ListCard card=new ListCard(this);
            String meta=getString(R.string.document_meta_date, size(f.length()), formatDate(f.lastModified()));
            card.bind(Documents.title(f), meta, null, ()->open(f,Screen.LIBRARY), ()->documentActions(f));
            add(list, card, matches==1?0:Tokens.DP_SPACE_1);
        }
        count.setText(getResources().getQuantityString(R.plurals.pdf_count, matches, matches));
        if(matches>60)add(list, Ui.text(this, Ui.Role.CAPTION, getString(R.string.showing_newest_60)), Tokens.DP_SPACE_1);
        if(matches==0){
            boolean searching=!q.isEmpty();
            LinearLayout empty=cardBox();
            add(empty, Ui.text(this, Ui.Role.BODY_STRONG,
                    getString(searching?R.string.no_matching_documents:R.string.start_with_scan)), 0);
            TextView hint=Ui.text(this, Ui.Role.BODY,
                    getString(searching?R.string.empty_search_hint:R.string.empty_library_hint));
            Ui.setMuted(hint);
            add(empty, hint, Tokens.DP_SPACE_1);
            add(list, empty, Tokens.DP_SPACE_1);
        }
    }

    private static String formatDate(long millis){
        return new SimpleDateFormat("dd/MM/yyyy", new Locale("en","IN")).format(new Date(millis));
    }

    private void toolsContent(){
        add(body, Ui.text(this, Ui.Role.TITLE, getString(R.string.tools)), 0);
        add(body, new ToolCard(this, R.drawable.ic_file,
                getString(R.string.compress_a_pdf), getString(R.string.compress_a_pdf_subtitle),
                ()->chooseDocument(true)), Tokens.DP_SPACE_1);
        add(body, new ToolCard(this, R.drawable.ic_image,
                getString(R.string.photos_to_pdf), getString(R.string.photos_to_pdf_subtitle),
                this::pickImages), Tokens.DP_SPACE_1);
        add(body, new ToolCard(this, R.drawable.ic_camera,
                getString(R.string.scan_a_page), getString(R.string.scan_a_page_subtitle),
                this::capture), Tokens.DP_SPACE_1);
        add(body, new ToolCard(this, R.drawable.ic_import,
                getString(R.string.import_a_pdf), getString(R.string.import_a_pdf_subtitle),
                this::pickPdf), Tokens.DP_SPACE_1);
        bottomNav(1);
    }

    private void chooseDocument(boolean compression){
        List<File> files=docs.list();
        if(files.isEmpty()){
            showMessage(R.string.add_pdf_first_title, R.string.add_pdf_first_message);
            return;
        }
        LinearLayout content=vertical();
        for(File f:files){
            content.addView(Sheet.row(this, 0, Documents.title(f), false, ()->{
                if(compression){selected=f;detailBack=Screen.TOOLS;target="";go(Screen.COMPRESS);}
                else open(f,route);
            }), new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        }
        Sheet.show(this, getString(R.string.choose_a_pdf), content);
    }

    private void openActions(){
        if(selected!=null)documentActions(selected);
    }

    private void documentActions(File f){
        LinearLayout content=vertical();
        content.addView(Sheet.row(this, R.drawable.ic_file, getString(R.string.compress_pdf_title), false, ()->{
            selected=f;target="";go(Screen.COMPRESS);
        }), new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        content.addView(Sheet.row(this, R.drawable.ic_trash, getString(R.string.delete_from_library), false,
                ()->deleteFile(f)), new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        Sheet.show(this, getString(R.string.document_actions), content);
    }

    private void deleteFile(File f){
        AppDialog.show(this, getString(R.string.delete_pdf_title), getString(R.string.delete_pdf_message),
                getString(R.string.keep_file), getString(R.string.delete), true, ()->{
                    if(f.delete()){
                        if(selected==f)selected=null;
                        go(Screen.LIBRARY);
                    }else{
                        AppDialog.showMessage(this, getString(R.string.cannot_delete_pdf_title),
                                getString(R.string.cannot_delete_pdf_message), getString(R.string.got_it));
                    }
                });
    }

    private void open(File f,Screen from){selected=f;detailBack=from;page=0;pages=1;go(Screen.DETAIL);}

    private void detailContent(File file){
        Palette p=Theme.palette();
        add(body, Ui.text(this, Ui.Role.CAPTION,
                getString(R.string.document_meta_library, size(file.length()))), 0);

        FrameLayout stage=new FrameLayout(this);
        stage.setMinimumHeight(Ui.px(this, Tokens.DP_PREVIEW_MIN));
        stage.setBackground(Ui.rounded(this, p.paper, p.cardBorder, Tokens.DP_HAIRLINE, Tokens.DP_R2));
        int stagePad=Ui.px(this, Tokens.DP_SPACE_1);
        stage.setPaddingRelative(stagePad, stagePad, stagePad, stagePad);

        ImageView preview=new ImageView(this);
        preview.setScaleType(ImageView.ScaleType.FIT_CENTER);
        preview.setAdjustViewBounds(true);
        preview.setContentDescription(getString(R.string.pdf_page_preview));
        stage.addView(preview, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT));

        TextView loading=Ui.text(this, Ui.Role.BODY, getString(R.string.opening_page));
        Ui.setMuted(loading);
        loading.setGravity(Gravity.CENTER);
        stage.addView(loading, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
        add(body, stage, Tokens.DP_SPACE_1);

        LinearLayout pager=horizontal();
        IconButton previous=IconButton.plain(this, R.drawable.ic_chevron_left, getString(R.string.previous_page),
                ()->{if(page>0){page--;render();}});
        pager.addView(previous);
        TextView indexView=Ui.text(this, Ui.Role.BODY_STRONG, "");
        indexView.setGravity(Gravity.CENTER);
        addGrow(pager, indexView, 1);
        IconButton next=IconButton.plain(this, R.drawable.ic_chevron_right, getString(R.string.next_page),
                ()->{if(page+1<pages){page++;render();}});
        pager.addView(next);
        add(body, pager, Tokens.DP_SPACE_1);
        setPageEnabled(previous, false);
        setPageEnabled(next, false);

        TextView fallback=Ui.text(this, Ui.Role.BODY, "");
        Ui.setMuted(fallback);
        fallback.setVisibility(View.GONE);
        add(body, fallback, Tokens.DP_SPACE_1);

        int generation=renderId, wanted=page;
        io.execute(()->{
            try{
                int total=Documents.pageCount(file);
                int n=Math.min(wanted,total-1);
                Bitmap bm=Documents.preview(file,n,1400);
                runOnUiThread(()->{
                    if(generation==renderId&&!isFinishing()){
                        pages=total;page=n;
                        loading.setVisibility(View.GONE);
                        preview.setImageBitmap(bm);
                        preview.setContentDescription(getString(R.string.pdf_page_description, n+1, total));
                        indexView.setText(getString(R.string.page_index, n+1, total));
                        updatePageButtons(previous, next, total, n);
                    }else bm.recycle();
                });
            }catch(Exception e){
                runOnUiThread(()->{
                    if(generation==renderId){
                        stage.setVisibility(View.GONE);
                        pager.setVisibility(View.GONE);
                        fallback.setText(getString(R.string.preview_unavailable));
                        fallback.setVisibility(View.VISIBLE);
                    }
                });
            }
        });

        LinearLayout area=buttonArea();
        LinearLayout actions=horizontal();
        addWeight(actions, Buttons.secondary(this, getString(R.string.save_a_copy), 0, ()->export(file)), 1);
        addWeightStartingAt(actions, Buttons.primary(this, getString(R.string.share_pdf), 0, ()->share(file)),
                1, Tokens.DP_SPACE_1);
        add(area, actions, 0);
        setBottom(area);
    }

    private static void setPageEnabled(IconButton button, boolean enabled){
        button.setEnabled(enabled);
        button.setAlpha(enabled?1f:Tokens.ALPHA_DISABLED);
    }

    private void updatePageButtons(IconButton previous, IconButton next, int total, int index){
        setPageEnabled(previous, index>0);
        setPageEnabled(next, index+1<total);
        if(total<2){
            previous.setVisibility(View.INVISIBLE);
            next.setVisibility(View.INVISIBLE);
        }
    }

    private void compressContent(File file){
        LinearLayout source=cardBox();
        add(source, Ui.text(this, Ui.Role.BODY_STRONG, Documents.title(file)), 0);
        add(source, Ui.text(this, Ui.Role.CAPTION,
                getString(R.string.original_meta, size(file.length()))), Tokens.DP_SPACE_HALF);
        add(body, source, 0);

        add(body, Ui.text(this, Ui.Role.BODY_STRONG, getString(R.string.target_size_kb)), Tokens.DP_SPACE_3);

        TextField field=new TextField(this, getString(R.string.target_hint));
        EditText input=field.editText();
        input.setInputType(InputType.TYPE_CLASS_NUMBER);
        input.setContentDescription(getString(R.string.target_description));
        input.setText(target);
        add(body, field, Tokens.DP_SPACE_1);

        input.addTextChangedListener(new TextWatcher(){
            public void beforeTextChanged(CharSequence s,int start,int c,int after){}
            public void onTextChanged(CharSequence s,int start,int before,int c){field.setError(null);}
            public void afterTextChanged(Editable s){}
        });

        TextView note=Ui.text(this, Ui.Role.BODY, getString(R.string.compress_note));
        Ui.setMuted(note);
        add(body, note, Tokens.DP_SPACE_2);

        LinearLayout area=buttonArea();
        add(area, Buttons.primary(this, getString(R.string.next), 0, ()->{
            target=input.getText().toString().trim();
            long kb;
            try{
                kb=Long.parseLong(target);
                if(kb<1||kb>150000)throw new NumberFormatException();
            }catch(NumberFormatException e){
                hideKeyboard();
                field.setError(getString(R.string.error_enter_whole_number));
                return;
            }
            File original=file;
            long bytes=kb*1000;
            if(bytes>=original.length()){
                hideKeyboard();
                field.setError(getString(R.string.error_original_fits));
                return;
            }
            hideKeyboard();
            runCancelable(getString(R.string.progress_making_copy),
                    canceled->docs.compress(original,bytes,canceled),
                    r->{dropResult();result=r;savedResult=null;go(Screen.RESULT);},
                    true);
        }), 0);
        setBottom(area);
    }

    private int resultTitleRes(){
        if(savedResult!=null)return R.string.saved_to_library;
        if(result.reached())return R.string.target_reached;
        if(result.smaller())return R.string.above_target;
        return R.string.no_smaller_copy;
    }

    private void resultContent(){
        Documents.Result r=result;
        boolean smaller=r.smaller();
        boolean hit=r.reached();
        boolean saved=savedResult!=null;

        TextView note=Ui.text(this, Ui.Role.BODY, getString(
                saved?R.string.result_note_saved:smaller?R.string.result_note_smaller:R.string.result_note_not_smaller));
        Ui.setMuted(note);
        add(body, note, 0);

        LinearLayout metrics=cardBox();
        metrics.addView(Ui.text(this, Ui.Role.DISPLAY,
                smaller?getString(R.string.result_sizes, size(r.original), size(r.file.length())):size(r.original)),
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        String targetLine=(smaller&&!hit)
                ?getString(R.string.result_target_over, size(r.target), size(r.file.length()-r.target))
                :getString(R.string.result_target, size(r.target));
        add(metrics, Ui.text(this, Ui.Role.CAPTION, targetLine), Tokens.DP_SPACE_HALF);
        TextView status=Ui.text(this, Ui.Role.BODY_STRONG,
                saved?Documents.title(savedResult):getString(R.string.not_saved_yet));
        Ui.setAccent(status);
        add(metrics, status, Tokens.DP_SPACE_1);
        add(body, metrics, Tokens.DP_SPACE_1);

        if(smaller){
            add(body, Ui.text(this, Ui.Role.SHEET_TITLE, getString(R.string.compare_page_1)), Tokens.DP_SPACE_3);
            LinearLayout compare=horizontal();
            addWeight(compare, compareTile(getString(R.string.compare_original), selected), 1);
            addWeightStartingAt(compare, compareTile(getString(R.string.compare_smaller_copy), r.file),
                    1, Tokens.DP_SPACE_1);
            add(body, compare, Tokens.DP_SPACE_1);
            add(body, Ui.text(this, Ui.Role.CAPTION, getString(R.string.tap_page_inspect)), Tokens.DP_SPACE_1);
        }

        LinearLayout area=buttonArea();
        if(saved){
            File f=savedResult;
            LinearLayout actions=horizontal();
            addWeight(actions, Buttons.secondary(this, getString(R.string.open_pdf), 0, ()->{dropResult();open(f,Screen.LIBRARY);}), 1);
            addWeightStartingAt(actions, Buttons.primary(this, getString(R.string.share_pdf), 0, ()->share(f)),
                    1, Tokens.DP_SPACE_1);
            add(area, actions, 0);
        }else if(smaller){
            add(area, Buttons.primary(this, getString(R.string.keep_this_copy), 0, ()->{
                File from=r.file;
                String name=getString(R.string.compressed_file_name, Documents.title(selected));
                run(getString(R.string.saving_a_copy), ()->docs.publish(from,name), f->{savedResult=f;render();});
            }), 0);
            add(area, Buttons.secondary(this, getString(R.string.try_another_size), 0,
                    ()->{dropResult();go(Screen.COMPRESS);}), Tokens.DP_SPACE_1);
        }else{
            add(area, Buttons.primary(this, getString(R.string.back_to_settings), 0,
                    ()->{dropResult();go(Screen.COMPRESS);}), 0);
        }
        setBottom(area);
    }

    private View compareTile(CharSequence label, File f){
        Palette p=Theme.palette();
        LinearLayout tile=new LinearLayout(this);
        tile.setOrientation(LinearLayout.VERTICAL);
        int pad=Ui.px(this, Tokens.DP_SPACE_1);
        tile.setPaddingRelative(pad, pad, pad, pad);
        tile.setBackground(Ui.ripple(this,
                Ui.rounded(this, p.card, p.cardBorder, Tokens.DP_HAIRLINE, Tokens.DP_R2),
                Tokens.DP_R2));
        tile.setClickable(true);
        tile.setFocusable(true);
        tile.setOnClickListener(v->openFullPage(label, f));

        ImageView image=new ImageView(this);
        image.setScaleType(ImageView.ScaleType.FIT_CENTER);
        image.setBackground(Ui.rounded(this, p.paper, 0, 0, Tokens.DP_R1));
        LinearLayout.LayoutParams imageLp=new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, Ui.px(this, Tokens.DP_TILE_H));
        tile.addView(image, imageLp);

        TextView title=Ui.text(this, Ui.Role.BODY_STRONG, label);
        title.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams titleLp=new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        titleLp.topMargin=Ui.px(this, Tokens.DP_SPACE_1);
        tile.addView(title, titleLp);

        int generation=renderId;
        io.execute(()->{
            try{
                Bitmap b=Documents.preview(f,0,420);
                runOnUiThread(()->{
                    if(generation==renderId&&!isFinishing())image.setImageBitmap(b);
                    else b.recycle();
                });
            }catch(Exception ignored){}
        });
        return tile;
    }

    private void openFullPage(CharSequence label, File f){
        run(getString(R.string.opening_page), ()->Documents.preview(f,0,1700), bitmap->{
            ImageView full=new ImageView(this);
            full.setScaleType(ImageView.ScaleType.FIT_CENTER);
            full.setAdjustViewBounds(true);
            full.setMaxHeight(Math.round(getResources().getDisplayMetrics().heightPixels * FULL_PAGE_MAX_HEIGHT_SHARE));
            full.setImageBitmap(bitmap);
            Dialog dialog=Sheet.show(this, getString(R.string.page_sheet_title, label), full);
            dialog.setOnDismissListener(d->{full.setImageDrawable(null);bitmap.recycle();});
        });
    }

    private void capture(){
        try{
            File dir=new File(getCacheDir(),"capture");if(!dir.isDirectory()&&!dir.mkdirs())throw new IOException();
            capture=File.createTempFile("page-",".jpg",dir);Uri uri=uri(capture);
            Intent i=new Intent(MediaStore.ACTION_IMAGE_CAPTURE).putExtra(MediaStore.EXTRA_OUTPUT,uri);
            i.setClipData(ClipData.newRawUri(getString(R.string.scan_page_clip_label),uri));i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
            startActivityForResult(i,TAKE_PHOTO);
        }catch(ActivityNotFoundException|IOException e){if(capture!=null)capture.delete();capture=null;showMessage(R.string.camera_not_available_title,R.string.camera_not_available_message);}
    }
    private void pickPdf(){ Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("application/pdf");i.addCategory(Intent.CATEGORY_OPENABLE);tryActivity(i,PICK_PDF); }
    private void pickImages(){ Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("image/*").putExtra(Intent.EXTRA_ALLOW_MULTIPLE,true);i.addCategory(Intent.CATEGORY_OPENABLE);tryActivity(i,PICK_IMAGES); }
    private void export(File f){
        exportFrom=f;Intent i=new Intent(Intent.ACTION_CREATE_DOCUMENT).setType("application/pdf").putExtra(Intent.EXTRA_TITLE,f.getName());
        i.addCategory(Intent.CATEGORY_OPENABLE);tryActivity(i,SAVE);
    }
    private void tryActivity(Intent i,int code){try{startActivityForResult(i,code);}catch(ActivityNotFoundException e){showMessage(R.string.file_picker_not_available_title,R.string.file_picker_not_available_message);}}
    private Uri uri(File f){return FileProvider.getUriForFile(this,getPackageName()+".files",f);}
    private void share(File file){
        Uri u=uri(file); Intent i=new Intent(Intent.ACTION_SEND).setType("application/pdf").putExtra(Intent.EXTRA_STREAM,u);
        i.setClipData(ClipData.newRawUri(file.getName(),u));i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);startActivity(Intent.createChooser(i,getString(R.string.share_pdf)));
    }
    private String newName(String prefix){return prefix+" "+new java.text.SimpleDateFormat("dd-MM-yyyy HHmm",Locale.ROOT).format(new Date());}
    @Override protected void onActivityResult(int code,int rc,Intent data){
        super.onActivityResult(code,rc,data);
        if(code==TAKE_PHOTO){
            File f=capture;capture=null;if(f==null)return;
            if(rc!=RESULT_OK||f.length()==0){f.delete();if(rc==RESULT_OK)showMessage(R.string.no_photo_saved_title,R.string.no_photo_saved_message);return;}
            run(getString(R.string.creating_a_pdf),()->{try{return docs.photos(Collections.singletonList(uri(f)),newName("Scan"));}finally{f.delete();}},out->open(out,Screen.LIBRARY));
        }else if(code==SAVE){
            File f=exportFrom;exportFrom=null;
            if(rc==RESULT_OK&&data!=null&&data.getData()!=null&&f!=null){
                Uri u=data.getData();run(getString(R.string.saving_a_copy),()->{docs.export(f,u);return f;},out->Snack.show(this,getString(R.string.pdf_saved_snack),null,null,0));
            }
        }else if(rc==RESULT_OK&&data!=null){
            if(code==PICK_PDF&&data.getData()!=null){Uri u=data.getData();run(getString(R.string.importing_pdf),()->docs.importPdf(u),f->open(f,Screen.LIBRARY));}
            if(code==PICK_IMAGES){
                List<Uri> uris=new ArrayList<>();ClipData items=data.getClipData();
                if(items!=null){for(int n=0;n<items.getItemCount();n++)if(items.getItemAt(n).getUri()!=null)uris.add(items.getItemAt(n).getUri());}
                else if(data.getData()!=null)uris.add(data.getData());
                if(!uris.isEmpty())run(getString(R.string.creating_a_pdf),()->docs.photos(uris,newName("Photos")),f->open(f,Screen.LIBRARY));
            }
        }
    }
    private <T> void run(String message,Job<T> worker,Done<T> done){
        runCancelable(message,canceled->worker.run(),done,false);
    }
    private <T> void runCancelable(String message,CancelableJob<T> worker,Done<T> done,boolean canCancel){
        if(busy)return;busy=true;
        AtomicBoolean canceled=new AtomicBoolean();
        final ProgressOverlay[] holder=new ProgressOverlay[1];
        Runnable onStop=canCancel?()->{
            canceled.set(true);
            ProgressOverlay overlay=holder[0];
            if(overlay!=null){
                overlay.setStopEnabled(false);
                overlay.setMessage(getString(R.string.stopping_after_page));
            }
        }:null;
        ProgressOverlay overlay=ProgressOverlay.show(this,message,
                canCancel?getString(R.string.stop):null,onStop);
        holder[0]=overlay;
        io.execute(()->{
            T value=null;Exception error=null;
            try{value=worker.run(canceled::get);}catch(Exception e){error=e;}
            T val=value;Exception failure=error;
            runOnUiThread(()->{
                if(isFinishing()||isDestroyed()){if(val instanceof Documents.Result)((Documents.Result)val).file.delete();return;}
                overlay.dismiss();busy=false;
                if(canceled.get()){
                    if(val instanceof Documents.Result)((Documents.Result)val).file.delete();
                    return;
                }
                if(failure==null){done.show(val);return;}
                if(failure instanceof Documents.InputTooLarge)showMessage(R.string.file_too_large_title,R.string.file_too_large_message);
                else if(failure instanceof Documents.LockedOrUnreadable)showMessage(R.string.cannot_read_pdf_title,R.string.cannot_read_pdf_message);
                else showMessage(R.string.cannot_finish_title,R.string.cannot_finish_message);
            });
        });
    }
    private void showMessage(int titleRes,int messageRes){
        AppDialog.showMessage(this,getString(titleRes),getString(messageRes),getString(R.string.got_it));
    }
    static String size(long bytes){
        NumberFormat n=NumberFormat.getNumberInstance(Locale.getDefault());n.setMaximumFractionDigits(1);
        if(bytes>=1_000_000)return n.format(bytes/1_000_000d)+"\u00A0MB";
        if(bytes>=1000)return n.format(bytes/1000d)+"\u00A0KB";
        return n.format(bytes)+"\u00A0B";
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
