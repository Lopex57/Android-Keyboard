package br.dita;
import android.inputmethodservice.InputMethodService;
import android.content.Intent;
import android.view.*;
import android.view.inputmethod.*;
import android.widget.*;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.speech.*;
import java.util.ArrayList;
import static android.text.InputType.*;

public class Keyboard extends InputMethodService {
 LinearLayout box;
 TextView status;
 boolean shift,caps,secret;
 android.content.SharedPreferences prefs(){return getSharedPreferences("dita",MODE_PRIVATE);}
 boolean enabled(String name){return prefs().getBoolean(name,true);}
 LinearLayout suggestions;
 String currentWord(){
  InputConnection ic=getCurrentInputConnection();
  if(!prose||ic==null||ic.getSelectedText(0)!=null)return "";
  CharSequence next=ic.getTextAfterCursor(1,0);
  if(next!=null&&next.length()>0&&Character.isLetterOrDigit(next.charAt(0)))return "";
  return Typing.word(before(48));
 }
 boolean replace(String word,String result){
  InputConnection ic=getCurrentInputConnection();
  if(ic==null||word.isEmpty()||!currentWord().equals(word))return false;
  ic.beginBatchEdit();
  try{
   if(!ic.deleteSurroundingText(word.length(),0))return false;
   insert(result);return true;
  }finally{ic.endBatchEdit();}
 }
 void refresh(){
  if(suggestions==null)return;
  suggestions.removeAllViews();
  String word=currentWord();
  for(String s:Typing.suggest(word,prefs().getString("words",""))){
   TextView t=key(suggestions,s,1,false,()->replace(word,s+" "));
   t.setText(s);t.setTextSize(15);t.setBackgroundColor(0xff101010);
  }
 }
 public void onUpdateSelection(int a,int b,int c,int d,int e,int f){
  super.onUpdateSelection(a,b,c,d,e,f);
  if(isInputViewShown())refresh();
 }
 long lastSpace;
 String accents="";
 boolean prose;
 String before(int count){
  InputConnection ic=getCurrentInputConnection();
  CharSequence s=ic==null||secret?null:ic.getTextBeforeCursor(count,0);
  return s==null?"":s.toString();
 }
 void space(){
  InputConnection ic=getCurrentInputConnection();
  if(ic==null)return;
  long now=android.os.SystemClock.uptimeMillis();
  if(prose&&lastSpace!=0&&Typing.period(before(2),now-lastSpace)&&ic.getSelectedText(0)==null){
   ic.beginBatchEdit();
   try{if(ic.deleteSurroundingText(1,0))insert(". ");}
   finally{ic.endBatchEdit();}
   return;
  }
  String w=currentWord();
  String fixed=Typing.correct(w,prefs().getString("words",""));
  if(!enabled("auto")||fixed.equals(w)||!replace(w,fixed+" "))insert(" ");
  lastSpace=now;
 }
 void slide(TextView bar){
  bar.setOnTouchListener(new View.OnTouchListener(){
   float origin;
   boolean moved;
   public boolean onTouch(View view,MotionEvent event){
    float x=event.getRawX();
    switch(event.getActionMasked()){
     case MotionEvent.ACTION_DOWN:origin=x;moved=false;view.setPressed(true);break;
     case MotionEvent.ACTION_MOVE:
      int step=dp(14);
      int delta=(int)((x-origin)/step);
      if(delta!=0){
       moved=true;lastSpace=0;cancel();
       for(int i=0;i<Math.abs(delta);i++)
        sendDownUpKeyEvents(delta>0?KeyEvent.KEYCODE_DPAD_RIGHT:KeyEvent.KEYCODE_DPAD_LEFT);
       origin+=delta*step;
      }
      break;
     case MotionEvent.ACTION_UP:view.setPressed(false);if(!moved)view.performClick();break;
     case MotionEvent.ACTION_CANCEL:view.setPressed(false);break;
    }
    return true;
   }
  });
 }
 int page;
 SpeechRecognizer voice;
 int dp(int x){return Math.round(x*getResources().getDisplayMetrics().density);}
 public boolean onEvaluateFullscreenMode(){return false;}
 public View onCreateInputView(){
  box=new LinearLayout(this);
  box.setOrientation(1);
  box.setBackgroundColor(0xff000000);
  box.setPadding(dp(5),dp(3),dp(5),dp(9));
  render();
  return box;
 }
 public void onStartInput(EditorInfo e,boolean restarting){
  super.onStartInput(e,restarting);
  cancel();
  int type=e.inputType&TYPE_MASK_CLASS, variation=e.inputType&TYPE_MASK_VARIATION;
  secret=(type==TYPE_CLASS_TEXT&&(variation==TYPE_TEXT_VARIATION_PASSWORD||
   variation==TYPE_TEXT_VARIATION_WEB_PASSWORD||variation==TYPE_TEXT_VARIATION_VISIBLE_PASSWORD))
   ||(type==TYPE_CLASS_NUMBER&&variation==TYPE_NUMBER_VARIATION_PASSWORD);
  page=type==TYPE_CLASS_NUMBER||type==TYPE_CLASS_PHONE?1:0;
  prose=!secret&&type==TYPE_CLASS_TEXT&&(variation==0||variation==TYPE_TEXT_VARIATION_SHORT_MESSAGE||
    variation==TYPE_TEXT_VARIATION_LONG_MESSAGE||variation==TYPE_TEXT_VARIATION_WEB_EDIT_TEXT)&&
    (e.inputType&TYPE_TEXT_FLAG_NO_SUGGESTIONS)==0;
  accents="";lastSpace=0;
  caps=false;
  shift=!secret&&e.initialSelStart==0&&(e.inputType&TYPE_TEXT_FLAG_CAP_SENTENCES)!=0;
  render();
 }
 public void onFinishInputView(boolean finishing){cancel();super.onFinishInputView(finishing);}
 public void onFinishInput(){cancel();super.onFinishInput();}
 public void onDestroy(){cancel();super.onDestroy();}
 LinearLayout row(){
  LinearLayout r=new LinearLayout(this);
  box.addView(r,-1,dp(getResources().getConfiguration().orientation==2?38:52));
  return r;
 }
 TextView key(LinearLayout r,String s,float weight,boolean highlight,Runnable action){
  TextView t=new TextView(this);
  t.setGravity(17); t.setText(s); t.setSingleLine();
  boolean toolbar=r==box.getChildAt(0);
  boolean space=s.equals("espaço"), enter=s.equals("Enter");
  int icon=s.equals("Trocar")?R.drawable.globe:s.equals("Ditar")?R.drawable.mic:
   s.equals("⌫")?R.drawable.erase:s.equals("⇧")?R.drawable.shift:enter?R.drawable.enter:0;
  int ink=highlight?0xff000000:action==null||space?0xffbdbdbd:0xfffafafa;
  t.setTextSize(android.util.TypedValue.COMPLEX_UNIT_DIP,toolbar||s.length()>1?14:21);
  t.setTextColor(ink);
  if(icon!=0){
   android.graphics.drawable.Drawable image=getDrawable(icon).mutate();
   image.setTint(ink);
   if(enter||s.equals("Ditar")){
    t.setCompoundDrawablesWithIntrinsicBounds(image,null,null,null);
    t.setCompoundDrawablePadding(dp(4));
    t.setPadding(dp(8),0,dp(6),0);
    t.setAutoSizeTextTypeUniformWithConfiguration(10,14,1,android.util.TypedValue.COMPLEX_UNIT_DIP);
   }else{
    t.setContentDescription(s.equals("⌫")?"Apagar":s.equals("⇧")?"Maiúsculas":"Trocar teclado");
    t.setText("");
    t.setForeground(image); t.setForegroundGravity(Gravity.CENTER);
   }
  }
  GradientDrawable bg=new GradientDrawable();
  boolean pill=space||enter||toolbar;
  bg.setColor(highlight?0xffffffff:toolbar&&!s.equals("Ditar")?0xff000000:
    pill||icon!=0||s.length()>1?0xff202020:0xff111111);
  if(!highlight&&(space||s.equals("Ditar")))bg.setStroke(1,0xff505050);
  bg.setCornerRadius(dp(pill?30:10));
  t.setBackground(new android.graphics.drawable.RippleDrawable(android.content.res.ColorStateList.valueOf(0x44ffffff),bg,null));
  LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-1,weight);
  int m=dp(2);lp.setMargins(m,dp(toolbar?6:3),m,dp(toolbar?6:3));r.addView(t,lp);
  if(action!=null)t.setOnClickListener(v->{v.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);action.run();});
  return t;
 }
 void letters(LinearLayout r,String line){
  for(char c:line.toCharArray()){
   String s=String.valueOf(shift&&page!=1?Character.toUpperCase(c):c);
   TextView letter=key(r,s,1,false,()->insert(s));
   String variants=Typing.accents(s);
   if(!variants.isEmpty())letter.setOnLongClickListener(v->{
    cancel();accents=variants;render();return true;
   });
  }
 }
 void render(){
  if(box==null)return;
  box.removeAllViews();
  LinearLayout r=row();
  if(!accents.isEmpty()){
   for(char option:accents.toCharArray()){
    String choice=String.valueOf(option);
    key(r,choice,1,false,()->{accents="";insert(choice);render();});
   }
   key(r,"×",1,false,()->{accents="";render();});
  }else{
  key(r,"Trocar",1.4f,false,()->{cancel();getSystemService(InputMethodManager.class).showInputMethodPicker();});
  status=key(r,voice!=null?"Ouvindo…":secret?"Senha":"Português (BR)",6.2f,false,null);
  if(!secret)key(r,voice==null?"Ditar":"Cancelar",2.4f,voice!=null,()->{if(voice==null)listen();else cancel();});
  }
  suggestions=prose&&enabled("suggest")?row():null;
  refresh();
  letters(row(),page==1?"1234567890":page==2?"áàâãéêíóôõ":"qwertyuiop");
  letters(row(),page==1?"@#$%&-+()/":page==2?"úüçñèìòù":"asdfghjklç");
  r=row();
  TextView up=key(r,page==1?"ABC":caps?"⇪":"⇧",1.5f,shift,()->{
   if(page==1)page=0;else {shift=!shift;caps=false;}render();
  });
  up.setOnLongClickListener(v->{caps=shift=true;page=0;render();return true;});
  letters(r,page==1?"*=:;!?_":page==2?"'’-!?/@":"zxcvbnm");
  TextView del=key(r,"⌫",1.5f,false,this::erase);
  del.setOnLongClickListener(v->{
   v.post(new Runnable(){public void run(){if(v.isPressed()&&v.isAttachedToWindow()){erase();v.postDelayed(this,75);}}});
   return true;
  });
  r=row();
  key(r,page==1?"ABC":"?123",1.6f,false,()->{page=page==1?0:1;render();});
  key(r,page==2?"ABC":"áê",1.2f,false,()->{page=page==2?0:2;render();});
  letters(r,",");
  slide(key(r,"espaço",3.8f,false,this::space));
  letters(r,".");
  key(r,"Enter",2.4f,true,this::enter);
 }
 void enter(){
  cancel();
  EditorInfo e=getCurrentInputEditorInfo();
  if(e!=null&&(e.inputType&TYPE_MASK_CLASS)==TYPE_CLASS_TEXT&&
     (e.inputType&TYPE_TEXT_FLAG_MULTI_LINE)!=0){
   insert("\n");
  }else if(!sendDefaultEditorAction(true)){
   sendDownUpKeyEvents(KeyEvent.KEYCODE_ENTER);
  }
 }
 void erase(){
  lastSpace=0;
  cancel();
  InputConnection ic=getCurrentInputConnection();
  if(ic==null)return;
  CharSequence sel=ic.getSelectedText(0);
  if(sel!=null&&sel.length()>0)ic.commitText("",1);
  else if(!ic.deleteSurroundingTextInCodePoints(1,0))sendDownUpKeyEvents(KeyEvent.KEYCODE_DEL);
 }
 void insert(String s){
  lastSpace=0;
  if(!accents.isEmpty()){accents="";render();}
  cancel();
  InputConnection ic=getCurrentInputConnection();
  if(ic!=null)ic.commitText(s,1);
  if(shift&&!caps||page==2){shift=caps;if(page==2)page=0;render();}
 }
 void cancel(){
  if(voice==null)return;
  SpeechRecognizer old=voice;voice=null;old.cancel();old.destroy();render();
 }
 void message(String text){Toast.makeText(this,text,Toast.LENGTH_SHORT).show();}
 void listen(){
  if(secret)return;
  if(checkSelfPermission("android.permission.RECORD_AUDIO")!=0){
   message("Autorize o microfone no app Dita.");
   startActivity(new Intent(this,Setup.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));return;
  }
  if(!SpeechRecognizer.isRecognitionAvailable(this)){message("Ative um serviço de reconhecimento de voz no Android.");return;}
  try{
   final SpeechRecognizer session=SpeechRecognizer.createSpeechRecognizer(this);
   voice=session;render();
   session.setRecognitionListener(new RecognitionListener(){
    public void onReadyForSpeech(Bundle b){}
    public void onBeginningOfSpeech(){}
    public void onRmsChanged(float v){}
    public void onBufferReceived(byte[] b){}
    public void onEvent(int e,Bundle b){}
    public void onPartialResults(Bundle b){}
    public void onEndOfSpeech(){if(voice==session)status.setText("Processando…");}
    public void onError(int code){
     if(voice!=session)return;
     cancel();
     message(code==2||code==1?"Verifique a conexão.":code==9?"Verifique a permissão do microfone.":"Não consegui transcrever. Tente de novo ("+code+").");
    }
    public void onResults(Bundle b){
     if(voice!=session||secret)return;
     ArrayList<String> list=b.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
     cancel();
     if(list==null||list.isEmpty()||list.get(0).trim().isEmpty()){message("Tente falar novamente.");return;}
     InputConnection ic=getCurrentInputConnection();
     if(ic==null)return;
     CharSequence prev=ic.getTextBeforeCursor(1,0);
     String s=list.get(0).trim();
     if(prev!=null&&prev.length()>0&&Character.isLetterOrDigit(prev.charAt(0))&&Character.isLetterOrDigit(s.charAt(0)))s=" "+s;
     insert(s);
    }
   });
   session.startListening(new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
    .putExtra(RecognizerIntent.EXTRA_LANGUAGE,"pt-BR")
    .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,RecognizerIntent.LANGUAGE_MODEL_FREE_FORM));
  }catch(RuntimeException e){cancel();message("Serviço de voz indisponível.");}
 }
}
