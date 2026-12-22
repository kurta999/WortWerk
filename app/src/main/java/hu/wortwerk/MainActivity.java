package hu.wortwerk;

import android.app.Activity;
import android.os.Bundle;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.speech.tts.TextToSpeech;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.TextPaint;
import android.text.method.LinkMovementMethod;
import android.text.style.ClickableSpan;
import android.view.*;
import android.widget.*;
import java.util.*;

public class MainActivity extends Activity {
    private final int INK=Color.rgb(25,49,45), GREEN=Color.rgb(20,104,92),
        BG=Color.rgb(246,247,242), MUTED=Color.rgb(91,111,104);
    private List<Vocabulary.Category> categories;
    private List<Reading> readings;
    private SharedPreferences prefs;
    private Set<String> learned;
    private LinearLayout page, body;
    private String screen="home", categoryId="", feedback="";
    private MatchingRound round;
    private TextToSpeech speech;
    private boolean speechReady;
    private int wordIndex=0;
    private int readingIndex=0;
    private float swipeStartX, swipeStartY;
    private boolean trackingSwipe;
    private final Random random=new Random();

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        prefs=getSharedPreferences("learning",MODE_PRIVATE);
        learned=new HashSet<>(prefs.getStringSet("learned",Collections.emptySet()));
        try {
            categories=Vocabulary.read(getAssets().open("vocabulary.txt"));
            readings=Reading.read(getAssets().open("readings.txt"));
        }
        catch(Exception e) { TextView error=new TextView(this); error.setText("A tananyag nem tölthető be."); setContentView(error); return; }
        if(state!=null) {
            screen=state.getString("screen","home"); categoryId=state.getString("category","");
            wordIndex=state.getInt("word",0); feedback=state.getString("feedback","");
            readingIndex=state.getInt("reading",0);
            ArrayList<String> left=state.getStringArrayList("left");
            if(left!=null) {
                round=new MatchingRound(left,random);
                round.left.clear(); round.left.addAll(left);
                round.right.clear(); round.right.addAll(state.getStringArrayList("right"));
                round.matched.addAll(state.getStringArrayList("matched"));
                round.selected=state.getString("selected"); round.attempts=state.getInt("attempts");
            }
        }
        speech=new TextToSpeech(this,status -> {
            if(status==TextToSpeech.SUCCESS) {
                int result=speech.setLanguage(Locale.GERMAN);
                speechReady=result!=TextToSpeech.LANG_MISSING_DATA && result!=TextToSpeech.LANG_NOT_SUPPORTED;
                speech.setSpeechRate(0.85f);
            }
        });
        render();
    }
    private int dp(int n) { return Math.round(n*getResources().getDisplayMetrics().density); }
    private GradientDrawable shape(int color) {
        GradientDrawable d=new GradientDrawable(); d.setColor(color); d.setCornerRadius(dp(14)); return d;
    }
    private TextView text(String value,int size,int color,boolean bold) {
        TextView t=new TextView(this); t.setText(value); t.setTextSize(size); t.setTextColor(color);
        t.setPadding(0,dp(3),0,dp(3));
        if(bold)t.setTypeface(Typeface.DEFAULT,Typeface.BOLD);
        return t;
    }
    private Button button(String label, boolean primary, Runnable action) {
        Button b=new Button(this); b.setText(label); b.setAllCaps(false); b.setTextSize(14);
        b.setTextColor(primary?Color.WHITE:GREEN); b.setBackground(shape(primary?GREEN:Color.rgb(231,239,232)));
        b.setMinimumHeight(dp(44)); b.setMinHeight(dp(44));
        b.setMinimumWidth(0); b.setMinWidth(0); b.setPadding(dp(8),dp(5),dp(8),dp(5));
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2); lp.setMargins(0,dp(3),0,dp(3));
        b.setLayoutParams(lp); b.setOnClickListener(v -> action.run()); return b;
    }
    private LinearLayout panel() {
        LinearLayout p=new LinearLayout(this); p.setOrientation(LinearLayout.VERTICAL);
        p.setPadding(dp(14),dp(10),dp(14),dp(10)); p.setBackground(shape(Color.WHITE));
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2); lp.setMargins(0,dp(5),0,dp(5));
        p.setLayoutParams(lp); body.addView(p); return p;
    }
    private Vocabulary.Category category() {
        for(Vocabulary.Category c:categories) if(c.id.equals(categoryId)) return c;
        return categories.get(0);
    }
    private Vocabulary.Word word(String id) {
        for(Vocabulary.Word w:category().words) if(w.id.equals(id))return w;
        throw new IllegalArgumentException(id);
    }
    private void render() {
        stopSpeech();
        page=new LinearLayout(this); page.setOrientation(LinearLayout.VERTICAL); page.setBackgroundColor(BG);
        page.setOnApplyWindowInsetsListener((v,insets)-> {
            v.setPadding(insets.getSystemWindowInsetLeft(),insets.getSystemWindowInsetTop(),
                insets.getSystemWindowInsetRight(),insets.getSystemWindowInsetBottom()); return insets;
        });
        setContentView(page); page.requestApplyInsets();
        ScrollView scroll=new ScrollView(this); scroll.setFillViewport(true);
        page.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        body=new LinearLayout(this); body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(dp(14),dp(8),dp(14),dp(16)); scroll.addView(body);
        if(screen.equals("reading")) body.addView(button("‹  Olvasmányok",false,()->{screen="readings";render();}));
        else if(!screen.equals("home")) body.addView(button("‹  Főoldal",false,()->{screen="home";render();}));
        if(screen.equals("home")) home();
        else if(screen.equals("learn")) learn();
        else if(screen.equals("readings")) readingList();
        else if(screen.equals("reading")) showReading();
        else practice();
    }
    private int totalWords() {
        int total=0;
        for(Vocabulary.Category c:categories) total+=c.words.size();
        return total;
    }
    private Set<String> practiced(Vocabulary.Category c) {
        Set<String> result=new HashSet<>(prefs.getStringSet("practiced-"+c.id,Collections.emptySet()));
        Set<String> valid=new HashSet<>();
        for(Vocabulary.Word w:c.words) valid.add(w.id);
        result.retainAll(valid);
        return result;
    }
    private void chooseWord() {
        Vocabulary.Category c=category();
        String[] labels=new String[c.words.size()];
        for(int i=0;i<labels.length;i++) {
            Vocabulary.Word w=c.words.get(i);
            labels[i]=(i+1)+". "+w.german+" — "+w.hungarian;
        }
        new android.app.AlertDialog.Builder(this)
            .setTitle("Válassz szót · "+c.words.size())
            .setSingleChoiceItems(labels,wordIndex,(dialog,index)->{
                wordIndex=index;dialog.dismiss();render();
            })
            .setNegativeButton("Mégse",null).show();
    }
    private void showAbout() {
        new android.app.AlertDialog.Builder(this)
            .setTitle("Névjegy · WortWerk")
            .setMessage("Német szókincs magyarul.\n\nKészítette: kurta999\n\nGitHub:\nhttps://github.com/kurta999/WortWerk")
            .setPositiveButton("GitHub megnyitása",(dialog,which)->{
                try {
                    startActivity(new android.content.Intent(android.content.Intent.ACTION_VIEW,
                        android.net.Uri.parse("https://github.com/kurta999/WortWerk")));
                } catch(android.content.ActivityNotFoundException e) {
                    Toast.makeText(this,"Nem található böngésző a hivatkozás megnyitásához.",Toast.LENGTH_LONG).show();
                }
            })
            .setNegativeButton("Bezárás",null)
            .show();
    }
    private void home() {
        body.addView(text("WortWerk  ·  HU → DE",18,GREEN,true));
        LinearLayout readingCard=panel();
        readingCard.addView(text("📖  Német olvasmányok",20,INK,true));
        readingCard.addView(text(readings.size()+" szöveg · A2–B1 · felolvasás és szómagyarázat",14,MUTED,false));
        readingCard.addView(button("Olvasmányok megnyitása →",true,()->{screen="readings";render();}));
        LinearLayout summary=panel();
        summary.addView(text("🌱  "+learned.size()+" / "+totalWords()+" szó megtanulva",21,GREEN,true));
        summary.addView(text("Válassz témát. Tanulj szavakat. Párosíts!",15,MUTED,false));
        for(Vocabulary.Category c:categories) {
            LinearLayout card=panel();
            card.addView(text(c.icon+"  "+c.title,20,INK,true));
            card.addView(text(c.subtitle,15,MUTED,false));
            int count=0; for(Vocabulary.Word w:c.words)if(learned.contains(w.id))count++;
            card.addView(text(count+" / "+c.words.size()+" megtanulva"+(prefs.contains("best-"+c.id)?"  ·  Legjobb: "+prefs.getInt("best-"+c.id,0)+"%":""),14,GREEN,true));
            card.addView(text("Gyakorolt szavak: "+practiced(c).size()+" / "+c.words.size(),14,MUTED,false));
            ProgressBar progress=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);
            progress.setMax(c.words.size());progress.setProgress(count);
            progress.setProgressTintList(android.content.res.ColorStateList.valueOf(GREEN));card.addView(progress);
            card.addView(button("Szavak felfedezése →",true,()->{categoryId=c.id;wordIndex=0;screen="learn";render();}));
            card.addView(button("Párosító gyakorlat",false,()->{categoryId=c.id;startRound();}));
        }
        body.addView(button("Névjegy · kurta999",false,()->showAbout()));
        body.addView(text("Offline szókincs · Saját tempó · Napi néhány perc",13,MUTED,false));
    }
    private void speak(String value) {
        if(!speechReady) {
            Toast.makeText(this,"A német felolvasáshoz telepíts német beszédhangot a telefon szövegfelolvasási beállításaiban.",Toast.LENGTH_LONG).show();
            return;
        }
        if(speech.speak(value,TextToSpeech.QUEUE_FLUSH,null,"word")==TextToSpeech.ERROR)
            Toast.makeText(this,"A felolvasás most nem elérhető.",Toast.LENGTH_SHORT).show();
    }
    private void stopSpeech() {
        if(speech!=null && speechReady) speech.stop();
    }

    private void readingList() {
        body.addView(text("📖  Német olvasmányok",22,INK,true));
        body.addView(text("Válassz témát. Koppints a szövegben bármelyik szóra a magyar jelentéséért.",14,MUTED,false));
        for(int i=0;i<readings.size();i++) {
            final int index=i;
            Reading reading=readings.get(i);
            Button item=button(reading.title+" · "+reading.level+"  →",false,()->{
                readingIndex=index;screen="reading";render();
            });
            item.setGravity(Gravity.CENTER_VERTICAL | Gravity.START);
            item.setPadding(dp(12),dp(6),dp(12),dp(6));
            body.addView(item);
        }
    }

    private void showReading() {
        Reading reading=readings.get(readingIndex);
        body.addView(text(reading.title,22,INK,true));
        body.addView(text(reading.level+"  ·  "+(readingIndex+1)+" / "+readings.size()+" olvasmány",13,MUTED,true));
        addButtonRow(body,button("🔊  Felolvasás",true,()->speak(reading.text)),
            button("■  Leállítás",false,()->stopSpeech()));
        body.addView(text("Koppints egy német szóra a magyar jelentéshez.",14,MUTED,false));
        LinearLayout card=panel();
        SpannableString content=new SpannableString(reading.text);
        for(Reading.Word word:reading.words) {
            content.setSpan(new ClickableSpan() {
                @Override public void onClick(View widget) {
                    new android.app.AlertDialog.Builder(MainActivity.this)
                        .setTitle(word.german)
                        .setMessage(word.hungarian)
                        .setNeutralButton("🔊 Meghallgatás",(dialog,which)->speak(word.german))
                        .setPositiveButton("Bezárás",null)
                        .show();
                }
                @Override public void updateDrawState(TextPaint paint) {
                    paint.setColor(INK);
                    paint.setUnderlineText(false);
                }
            },word.start,word.end,Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
        TextView passage=text("",20,INK,false);
        passage.setText(content);
        passage.setMovementMethod(LinkMovementMethod.getInstance());
        passage.setLineSpacing(dp(5),1f);
        card.addView(passage);
        Button previous=button("←  Előző szöveg",false,()->{readingIndex--;render();});
        Button next=button("Következő szöveg  →",true,()->{readingIndex++;render();});
        setAvailable(previous,readingIndex>0);
        setAvailable(next,readingIndex<readings.size()-1);
        addButtonRow(body,previous,next);
    }

    private void addButtonRow(LinearLayout parent, Button left, Button right) {
        LinearLayout row=new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams first=new LinearLayout.LayoutParams(0,-2,1);
        first.setMargins(0,dp(3),dp(4),dp(3));
        LinearLayout.LayoutParams second=new LinearLayout.LayoutParams(0,-2,1);
        second.setMargins(dp(4),dp(3),0,dp(3));
        row.addView(left,first);
        row.addView(right,second);
        parent.addView(row,new LinearLayout.LayoutParams(-1,-2));
    }

    private void setAvailable(Button button, boolean enabled) {
        button.setEnabled(enabled);
        button.setAlpha(enabled?1f:0.45f);
    }

    private void moveWord(int direction) {
        int next=wordIndex+direction;
        if(next>=0 && next<category().words.size()) {
            wordIndex=next;
            render();
        }
    }

    @Override public boolean dispatchTouchEvent(MotionEvent event) {
        if(screen.equals("learn")) {
            switch(event.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    swipeStartX=event.getX();
                    swipeStartY=event.getY();
                    trackingSwipe=true;
                    break;
                case MotionEvent.ACTION_MOVE:
                    if(Math.abs(event.getY()-swipeStartY)>dp(24) &&
                        Math.abs(event.getY()-swipeStartY)>Math.abs(event.getX()-swipeStartX)) {
                        trackingSwipe=false;
                    }
                    break;
                case MotionEvent.ACTION_POINTER_DOWN:
                case MotionEvent.ACTION_CANCEL:
                    trackingSwipe=false;
                    break;
                case MotionEvent.ACTION_UP:
                    float dx=event.getX()-swipeStartX;
                    float dy=event.getY()-swipeStartY;
                    if(trackingSwipe && Math.abs(dx)>=dp(64) && Math.abs(dx)>Math.abs(dy)*1.5f) {
                        trackingSwipe=false;
                        MotionEvent cancel=MotionEvent.obtain(event);
                        cancel.setAction(MotionEvent.ACTION_CANCEL);
                        super.dispatchTouchEvent(cancel);
                        cancel.recycle();
                        moveWord(dx<0?1:-1);
                        return true;
                    }
                    trackingSwipe=false;
                    break;
            }
        }
        return super.dispatchTouchEvent(event);
    }

    private void learn() {
        Vocabulary.Category c=category();
        Vocabulary.Word w=c.words.get(wordIndex);
        body.addView(text(c.icon+"  "+c.title,20,INK,true));
        body.addView(text("SZÓKÁRTYÁK  ·  "+(wordIndex+1)+" / "+c.words.size()+"  ·  Húzd jobbra vagy balra",12,MUTED,true));
        body.addView(button("Szó választása · "+c.words.size()+" szó",false,()->chooseWord()));
        LinearLayout card=panel();
        TextView icon=text(w.icon,42,INK,false); icon.setGravity(Gravity.CENTER); icon.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO); card.addView(icon);
        card.addView(text(w.german,24,INK,true));
        card.addView(text(w.hungarian,19,GREEN,false));
        card.addView(button("🔊  Szó meghallgatása",false,()->speak(w.german)));
        card.addView(text("PÉLDAMONDAT",12,MUTED,true));
        card.addView(text(w.example,18,INK,false));
        card.addView(text(w.translation,15,MUTED,false));
        card.addView(button("🔊  Mondat meghallgatása",false,()->speak(w.example)));
        card.addView(button(learned.contains(w.id)?"✓  Megtanultam — visszavonás":"Megtanultam",true,()->{
            if(!learned.add(w.id))learned.remove(w.id);
            prefs.edit().putStringSet("learned",new HashSet<>(learned)).apply();render();
        }));
        Button previous=button("←  Előző szó",false,()->moveWord(-1));
        Button next=button("Következő szó  →",true,()->moveWord(1));
        setAvailable(previous,wordIndex>0);
        setAvailable(next,wordIndex<c.words.size()-1);
        addButtonRow(body,previous,next);
        body.addView(button("Gyakorlás ebben a témában",false,()->startRound()));
        body.addView(text("A der, die és das a főnevek névelője. Tanuld a szóval együtt!",14,MUTED,false));
    }
    private void startRound() {
        List<String> ids=new ArrayList<>();
        for(Vocabulary.Word w:category().words)ids.add(w.id);
        Set<String> completed=practiced(category());
        if(completed.containsAll(ids)) {
            completed.clear();
            prefs.edit().remove("practiced-"+categoryId).apply();
        }
        round=new MatchingRound(PracticeDeck.next(ids,completed,random),random);
        feedback="";screen="practice";render();
    }
    private void practice() {
        if(round==null) {startRound();return;}
        body.addView(text(category().icon+"  "+category().title,20,INK,true));
        body.addView(text("Találd meg a párját!",22,INK,true));
        body.addView(text("Válassz egy magyar szót, majd a német párját.",16,MUTED,false));
        body.addView(text(round.matched.size()+" / "+round.left.size()+" pár  ·  "+round.attempts+" próbálkozás",15,GREEN,true));
        if(round.complete()) {
            int score=round.accuracy();
            int best=Math.max(score,prefs.getInt("best-"+categoryId,0));
            Set<String> completed=practiced(category());
            completed.addAll(round.left);
            prefs.edit().putInt("best-"+categoryId,best)
                .putStringSet("practiced-"+categoryId,new HashSet<>(completed)).apply();
            LinearLayout result=panel();
            result.addView(text("🎉  Szép munka!",24,INK,true));
            result.addView(text(score+"% pontosság",22,GREEN,true));
            result.addView(text(round.left.size()+" pár, "+round.attempts+" próbálkozás.\nLegjobb eredmény ebben a témában: "+best+"%",17,MUTED,false));
            result.addView(text("Gyakorolt szavak: "+completed.size()+" / "+category().words.size(),18,GREEN,true));
            boolean fullCycle=completed.size()==category().words.size();
            if(fullCycle) result.addView(text("A kategória minden szavát gyakoroltad!",17,INK,true));
            result.addView(button(fullCycle?"Új sorozat indítása":"Következő 5 szó",true,()->startRound()));
            result.addView(button("Szavak ismétlése",false,()->{screen="learn";wordIndex=0;render();}));
            return;
        }
        body.addView(text("Ebben a sorozatban: "+practiced(category()).size()+" / "+category().words.size()+" szó kész",14,MUTED,false));
        TextView status=text(feedback.isEmpty()?"Kezdd egy magyar szóval.":feedback,16,INK,true);
        status.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);body.addView(status);
        LinearLayout columns=new LinearLayout(this); columns.setOrientation(LinearLayout.HORIZONTAL);
        body.addView(columns);
        LinearLayout left=new LinearLayout(this),right=new LinearLayout(this);
        left.setOrientation(LinearLayout.VERTICAL);right.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,1);lp.setMargins(0,0,dp(6),0);columns.addView(left,lp);
        LinearLayout.LayoutParams rp=new LinearLayout.LayoutParams(0,-2,1);rp.setMargins(dp(6),0,0,0);columns.addView(right,rp);
        left.addView(text("MAGYAR",12,MUTED,true));right.addView(text("DEUTSCH",12,MUTED,true));
        for(String id:round.left) {
            boolean matched=round.matched.contains(id);
            Button b=button((matched?"✓ ":id.equals(round.selected)?"• ":"")+word(id).hungarian,id.equals(round.selected),()->{
                round.choose(id);feedback="Kiválasztva: "+word(id).hungarian;render();
            });
            b.setMinHeight(dp(58));b.setEnabled(!matched);b.setAlpha(matched?0.45f:1f);left.addView(b);
        }
        for(String id:round.right) {
            boolean matched=round.matched.contains(id);
            Button b=button((matched?"✓ ":"")+word(id).german,false,()->{
                if(round.selected==null){feedback="Először válassz egy magyar szót.";render();return;}
                String selected=round.selected;
                boolean correct=round.answer(id);
                feedback=correct?"✓ Helyes: "+word(selected).hungarian+" = "+word(id).german:"Még nem jó. Válassz újra egy magyar szót!";
                render();
            });
            b.setMinHeight(dp(58));b.setEnabled(!matched);b.setAlpha(matched?0.45f:1f);right.addView(b);
        }
    }
    @Override protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        out.putString("screen",screen);out.putString("category",categoryId);out.putInt("word",wordIndex);out.putString("feedback",feedback);
        out.putInt("reading",readingIndex);
        if(round!=null) {
            out.putStringArrayList("left",new ArrayList<>(round.left));out.putStringArrayList("right",new ArrayList<>(round.right));
            out.putStringArrayList("matched",new ArrayList<>(round.matched));out.putString("selected",round.selected);out.putInt("attempts",round.attempts);
        }
    }
    @Override public void onBackPressed() {
        if(screen.equals("reading")){screen="readings";render();}
        else if(!screen.equals("home")){screen="home";render();}else super.onBackPressed();
    }
    @Override protected void onPause() { stopSpeech();super.onPause(); }
    @Override protected void onDestroy() { if(speech!=null){speech.stop();speech.shutdown();}super.onDestroy(); }
}
