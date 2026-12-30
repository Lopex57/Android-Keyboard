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
 int page;
 SpeechRecognizer voice;
 int dp(int x){return Math.round(x*getResources().getDisplayMetrics().density);}
 public boolean onEvaluateFullscreenMode(){return false;}
 public View onCreateInputView(){
  box=new LinearLayout(this);
  box.setOrientation(1);
  box.setBackgroundColor(0xff102426);
  box.setPadding(dp(2),dp(2),dp(2),dp(6));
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
  caps=false;
  shift=!secret&&e.initialSelStart==0&&(e.inputType&TYPE_TEXT_FLAG_CAP_SENTENCES)!=0;
  render();
 }
 public void onFinishInputView(boolean finishing){cancel();super.onFinishInputView(finishing);}
 public void onFinishInput(){cancel();super.onFinishInput();}
 public void onDestroy(){cancel();super.onDestroy();}
 LinearLayout row(){
  LinearLayout r=new LinearLayout(this);
  box.addView(r,-1,dp(getResources().getConfiguration().orientation==2?36:49));
  return r;
 }
 TextView key(LinearLayout r,String s,float weight,boolean highlight,Runnable action){
  TextView t=new TextView(this);
  t.setGravity(17); t.setText(s); t.setSingleLine();
  t.setTextSize(s.length()>1?14:20);
  t.setTextColor(highlight?0xff102426:0xfff5fffd);
  GradientDrawable bg=new GradientDrawable();
  bg.setColor(highlight?0xff88ebc5:0xff294346); bg.setCornerRadius(dp(8));
  t.setBackground(new android.graphics.drawable.RippleDrawable(android.content.res.ColorStateList.valueOf(0x44ffffff),bg,null));
  LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-1,weight);
  int m=dp(2);lp.setMargins(m,m,m,m);r.addView(t,lp);
  if(action!=null)t.setOnClickListener(v->action.run());
  return t;
 }
 void letters(LinearLayout r,String line){
  for(char c:line.toCharArray()){
   String s=String.valueOf(shift&&page!=1?Character.toUpperCase(c):c);
   key(r,s,1,false,()->insert(s));
  }
 }
 void render(){
  if(box==null)return;
  box.removeAllViews();
  LinearLayout r=row();
  key(r,"Trocar",2,false,()->{cancel();getSystemService(InputMethodManager.class).showInputMethodPicker();});
  status=key(r,voice!=null?"Ouvindo…":secret?"Senha":"PT-BR",4,false,null);
  if(!secret)key(r,voice==null?"🎙 Ditar":"Cancelar",3,true,()->{if(voice==null)listen();else cancel();});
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
  key(r,"espaço",4,false,()->insert(" "));
  letters(r,".");
  key(r,"↵",1.5f,true,()->{cancel();if(!sendDefaultEditorAction(true))sendDownUpKeyEvents(KeyEvent.KEYCODE_ENTER);});
 }
 void erase(){
  cancel();
  InputConnection ic=getCurrentInputConnection();
  if(ic==null)return;
  CharSequence sel=ic.getSelectedText(0);
  if(sel!=null&&sel.length()>0)ic.commitText("",1);
  else if(!ic.deleteSurroundingTextInCodePoints(1,0))sendDownUpKeyEvents(KeyEvent.KEYCODE_DEL);
 }
 void insert(String s){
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
