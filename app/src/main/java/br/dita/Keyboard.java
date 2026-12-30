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
 Appearance colors;
 int rowHeight,keyboardWidth;
 void applyAppearance(){
  android.content.res.Configuration config=getResources().getConfiguration();
  boolean night=(config.uiMode&android.content.res.Configuration.UI_MODE_NIGHT_MASK)==android.content.res.Configuration.UI_MODE_NIGHT_YES;
  colors=new Appearance(prefs().getString("theme","dark"),night);
  rowHeight=Appearance.row(prefs().getInt("height",52),config.orientation==android.content.res.Configuration.ORIENTATION_LANDSCAPE);
  keyboardWidth=prefs().getInt("width",100);
  box.setBackgroundColor(colors.background);
  resize(box.getWidth());
 }
 int navigationBottom;
 boolean systemRequiresSwitcher;

 // The IME caption is separate from the phone's navigation and home gestures.
 private void requestCleanFooter(){
  if(android.os.Build.VERSION.SDK_INT<30||box==null)return;
  WindowInsetsController controller=box.getWindowInsetsController();
  if(controller!=null)controller.hide(WindowInsets.Type.captionBar());
  box.requestApplyInsets();
 }

 // Android 16 callback. Keep the public signature when compiling with SDK 35.
 public void onCustomImeSwitcherButtonRequestedVisible(boolean visible){
  if(systemRequiresSwitcher==visible)return;
  systemRequiresSwitcher=visible;
  if(box!=null&&isInputViewShown())box.post(()->{if(isInputViewShown())render();});
 }

 @SuppressWarnings("deprecation")
 void syncNavigation(View v,WindowInsets insets){
  if(v!=box||insets==null)return;
  int bottom;
  if(android.os.Build.VERSION.SDK_INT>=30){
   bottom=insets.getInsets(WindowInsets.Type.navigationBars()|
     WindowInsets.Type.captionBar()|WindowInsets.Type.mandatorySystemGestures()).bottom;
  }else bottom=insets.getSystemWindowInsetBottom();
  if(android.os.Build.VERSION.SDK_INT>=30&&v.isLaidOut()){
   WindowInsets root=v.getRootWindowInsets();
   if(root!=null){
    int system=root.getInsets(WindowInsets.Type.navigationBars()|
      WindowInsets.Type.captionBar()|WindowInsets.Type.mandatorySystemGestures()).bottom;
    int[] location=new int[2];
    v.getLocationInWindow(location);
    int reserved=Math.max(0,v.getRootView().getHeight()-location[1]-v.getHeight());
    bottom=Math.max(bottom,Math.max(0,system-reserved));
   }
  }
  if(navigationBottom!=bottom){
   navigationBottom=bottom;
   resize(v.getWidth());
  }
 }
 void resize(int width){
  int margin=dp(5)+Appearance.inset(width,keyboardWidth,dp(300));
  box.setPadding(margin,dp(3),margin,Appearance.bottomPadding(dp(9),navigationBottom));
 }
 public void onConfigurationChanged(android.content.res.Configuration config){
  super.onConfigurationChanged(config);
  if(box!=null&&isInputViewShown())render();
 }
 TextView status;
 boolean shift,caps,secret;
 android.content.SharedPreferences prefs(){return getSharedPreferences("dita",MODE_PRIVATE);}
 boolean enabled(String name){return prefs().getBoolean(name,true);}
 LinearLayout suggestions;
 // One snapshot per operation. Never request text from password fields.
 Typing.Context context(){
  InputConnection ic=getCurrentInputConnection();
  if(!prose||secret||ic==null)return null;
  if(android.os.Build.VERSION.SDK_INT>=31){
   android.view.inputmethod.SurroundingText snapshot=ic.getSurroundingText(48,1,0);
   if(snapshot!=null)
    return Typing.context(snapshot.getText(),snapshot.getSelectionStart(),snapshot.getSelectionEnd());
  }
  CharSequence selection=ic.getSelectedText(0);
  if(selection!=null&&selection.length()>0)return null;
  String left=before(48);
  CharSequence right=ic.getTextAfterCursor(1,0);
  return new Typing.Context(left,right);
 }
 boolean replace(String word,String result){
  InputConnection ic=getCurrentInputConnection();
  if(ic==null||word.isEmpty())return false;
  // Recheck the target on an explicit tap, even if the displayed candidate is stale.
  Typing.Context current=context();
  if(current==null||!current.word().equals(word))return false;
  return replaceSuffix(ic,word.length(),result);
 }
 boolean replaceSuffix(InputConnection ic,int length,String result){
  ic.beginBatchEdit();
  try{
   if(!ic.deleteSurroundingText(length,0))return false;
   insert(result);return true;
  }finally{ic.endBatchEdit();}
 }
 private final TextView[] candidates=new TextView[3];
 private String displayedWord="";
 private final Runnable pendingRefresh=this::refresh;
 void scheduleRefresh(){
  if(suggestions==null||!prose||secret||!enabled("suggest"))return;
  timer.removeCallbacks(pendingRefresh);
  timer.postDelayed(pendingRefresh,32);
 }
 void populateBar(){
  for(int i=0;i<candidates.length;i++){
   final int index=i;
   TextView t=key(suggestions,"Sugestão",1,false,()->{
    if(candidates[index]!=null&&!displayedWord.isEmpty())replace(displayedWord,candidates[index].getText()+" ");
   });
   candidates[i]=t;
   t.setVisibility(View.GONE);
  }
  showSuggestions("");
  scheduleRefresh();
 }
 void showSuggestions(String word){
  displayedWord=word;
  int count=0;
  if(!word.isEmpty()){
   for(String suggestion:Typing.suggest(word,prefs().getString("words",""))){
    TextView t=candidates[count++];
    t.setText(suggestion);t.setTextColor(colors.text);t.setEnabled(true);t.setVisibility(View.VISIBLE);
   }
  }
  if(count==0){
   TextView label=candidates[count++];
   label.setText("Português (BR)");label.setTextColor(colors.muted);
   label.setEnabled(false);label.setVisibility(View.VISIBLE);
  }
  while(count<candidates.length)candidates[count++].setVisibility(View.GONE);
 }
 void refresh(){
  if(suggestions==null||!isInputViewShown()||!prose||secret)return;
  Typing.Context current=context();
  String word=current==null?"":current.word();
  if(!word.equals(displayedWord))showSuggestions(word);
 }
 public void onUpdateSelection(int a,int b,int c,int d,int e,int f){
  super.onUpdateSelection(a,b,c,d,e,f);
  if((a!=c||b!=d)&&isInputViewShown())scheduleRefresh();
 }
 long lastSpace;
 String accents="";
 int panel;
 final java.util.ArrayList<Clip> history=new java.util.ArrayList<>();
 final android.os.Handler timer=new android.os.Handler(android.os.Looper.getMainLooper());
 static final class Clip {
  String text;
  boolean pinned;
  long until;
  Clip(String s){text=s;until=android.os.SystemClock.elapsedRealtime()+3600000;}
 }
 void expire(){
  long now=android.os.SystemClock.elapsedRealtime();
  history.removeIf(item->!item.pinned&&item.until<=now);
 }
 void importClip(){
  if(secret)return;
  android.content.ClipData data=getSystemService(android.content.ClipboardManager.class).getPrimaryClip();
  if(data==null||data.getItemCount()==0){message("Nada para importar");return;}
  android.os.PersistableBundle extras=data.getDescription().getExtras();
  if(extras!=null&&extras.getBoolean("android.content.extra.IS_SENSITIVE",false)){
   message("Conteúdo sensível");return;
  }
  CharSequence text=data.getItemAt(0).getText();
  if(text==null||text.length()==0||text.length()>4000){message("Use texto de até 4000 caracteres");return;}
  expire();
  for(Clip item:history)if(item.text.contentEquals(text))return;
  if(history.size()>=10){message("Remova um item para liberar espaço");return;}
  history.add(0,new Clip(text.toString()));
  scheduleExpiry();render();
 }
 void scheduleExpiry(){
  timer.postDelayed(()->{expire();if(panel==2)render();},3600100);
 }
 Stickers stickers;
 int stickerFilter;
 String stickerQuery="";
 boolean searching;
 void manageStickers(boolean pick){
  startActivity(new Intent(this,StickerActivity.class).putExtra("pick",pick).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
 }
 void openMedia(int tab){
  if(secret)return;
  cancel();accents="";panel=tab;searching=false;stickerQuery="";stickerFilter=0;
  render();
 }
 void closeMedia(){
  panel=0;searching=false;stickerQuery="";render();
 }
 GradientDrawable rounded(int fill,int radius){
  GradientDrawable bg=new GradientDrawable();
  bg.setColor(fill);bg.setCornerRadius(dp(radius));return bg;
 }
 void mediaTab(LinearLayout group,int tab,int drawable,String title){
  boolean current=panel==tab;
  ImageButton button=icon(group,drawable,title,1,current,()->openMedia(tab));
  button.setSelected(current);
  button.setColorFilter(current?colors.text:colors.muted);
  button.setBackground(rounded(current?colors.utility:0x00000000,20));
  button.setPadding(0,0,0,0);
 }
 void mediaHeader(){
  LinearLayout nav=row();
  nav.setGravity(Gravity.CENTER_VERTICAL);
  ImageButton search=icon(nav,R.drawable.search,"Pesquisar",1.4f,false,()->{searching=true;render();});
  search.setBackgroundColor(0);
  LinearLayout group=new LinearLayout(this);
  GradientDrawable bg=rounded(colors.normal,24);
  bg.setStroke(Math.max(1,dp(1)),colors.utility);
  group.setBackground(bg);group.setPadding(dp(2),dp(2),dp(2),dp(2));
  nav.addView(group,new LinearLayout.LayoutParams(0,dp(Math.min(42,rowHeight-4)),4.2f));
  mediaTab(group,1,R.drawable.smile,"Emojis");
  mediaTab(group,4,R.drawable.sticker,"Figurinhas");
  TextView manage=key(nav,"Gerenciar",2.3f,false,()->manageStickers(false));
  manage.setContentDescription("Gerenciar figurinhas");
 }
 void emojiGrid(){
  java.util.List<EmojiCatalog.Item> items=EmojiCatalog.find(stickerQuery);
  GridView grid=new GridView(this);
  grid.setNumColumns(GridView.AUTO_FIT);
  grid.setColumnWidth(dp(43));grid.setStretchMode(GridView.STRETCH_COLUMN_WIDTH);
  grid.setAdapter(new BaseAdapter(){
   public int getCount(){return items.size();}
   public EmojiCatalog.Item getItem(int i){return items.get(i);}
   public long getItemId(int i){return i;}
   public View getView(int i,View recycled,ViewGroup parent){
    TextView t=recycled==null?new TextView(Keyboard.this):(TextView)recycled;
    t.setLayoutParams(new AbsListView.LayoutParams(-1,dp(Math.max(40,rowHeight))));
    t.setGravity(Gravity.CENTER);t.setIncludeFontPadding(false);
    t.setTextSize(android.util.TypedValue.COMPLEX_UNIT_DIP,26);
    t.setText(getItem(i).symbol);t.setContentDescription(getItem(i).description);
    return t;
   }
  });
  grid.setOnItemClickListener((parent,v,index,id)->{
   if(panel!=1||secret)return;
   if(pulse!=null)pulse.play(v);
   insert(items.get(index).symbol);
  });
  if(items.isEmpty()){
   TextView empty=new TextView(this);empty.setText("Nenhum emoji encontrado");
   empty.setGravity(Gravity.CENTER);empty.setTextColor(colors.muted);
   box.addView(empty,-1,3*dp(rowHeight));
  }else box.addView(grid,-1,3*dp(rowHeight));
  LinearLayout footer=row();
  key(footer,"ABC",1.4f,false,this::closeMedia);
  if(stickerQuery.isEmpty())key(footer,"Emojis",5,false,null);
  else key(footer,"Limpar · "+stickerQuery,5,false,()->openMedia(1));
  icon(footer,R.drawable.erase,"Apagar",1.4f,false,this::erase);
 }
 void mediaPanel(){
  if(searching){
   LinearLayout r=row();
   key(r,stickerQuery.isEmpty()?(panel==1?"Buscar emojis":"Buscar figurinhas"):stickerQuery,5,false,null);
   key(r,"Limpar",2,false,()->{stickerQuery="";render();});
   key(r,"Ver",2,true,()->{searching=false;render();});
   for(String line:new String[]{"qwertyuiop","asdfghjklç","zxcvbnm"}){
    LinearLayout lineRow=row();
    for(char c:line.toCharArray())key(lineRow,String.valueOf(c),1,false,()->{
     if(stickerQuery.length()<48)stickerQuery+=c;render();
    });
   }
   r=row();
   key(r,"Cancelar",2,false,()->{searching=false;stickerQuery="";render();});
   key(r,"espaço",4,false,()->{if(stickerQuery.length()<48)stickerQuery+=" ";render();});
   icon(r,R.drawable.erase,"Apagar",2,false,()->{
    if(!stickerQuery.isEmpty())stickerQuery=stickerQuery.substring(0,stickerQuery.length()-1);render();
   });
   return;
  }
  mediaHeader();
  if(panel==1){emojiGrid();return;}
  if(stickers==null)stickers=new Stickers(this);
  LinearLayout actions=row();
  key(actions,"ABC",1,false,this::closeMedia);
  key(actions,stickerQuery.isEmpty()?"Todas":"Limpar",1.35f,stickerFilter==0,()->openMedia(4));
  key(actions,"Recentes",1.8f,stickerFilter==2,()->{stickerFilter=2;render();});
  key(actions,"★",1,stickerFilter==1,()->{stickerFilter=1;render();}).setContentDescription("Favoritas");
  key(actions,"＋ Criar",1.6f,false,()->manageStickers(true));
  java.util.List<String> ids=stickers.filter(stickerFilter,stickerQuery);
  if(ids.isEmpty()){
   key(row(),"Nenhuma figurinha aqui",1,false,null);
   key(row(),"Criar da galeria",1,false,()->manageStickers(true));
   key(row(),"Segure uma figurinha para favoritar",1,false,null);
   return;
  }
  GridView grid=new GridView(this);
  grid.setNumColumns(GridView.AUTO_FIT);grid.setColumnWidth(dp(68));grid.setStretchMode(GridView.STRETCH_COLUMN_WIDTH);
  grid.setAdapter(new BaseAdapter(){
   public int getCount(){return ids.size();}
   public String getItem(int index){return ids.get(index);}
   public long getItemId(int index){return index;}
   public View getView(int index,View recycled,ViewGroup parent){
    ImageView tile=recycled==null?new ImageView(Keyboard.this):(ImageView)recycled;
    tile.setLayoutParams(new AbsListView.LayoutParams(-1,dp(74)));
    tile.setPadding(dp(4),dp(4),dp(4),dp(4));
    stickers.thumb(tile,getItem(index));return tile;
   }
  });
  grid.setOnItemClickListener((p,v,index,n)->sendSticker(ids.get(index)));
  grid.setOnItemLongClickListener((p,v,index,n)->{
   String id=ids.get(index);stickers.toggle(id);
   message(stickers.star(id)?"Adicionada às favoritas":"Removida das favoritas");
   if(stickerFilter==1)render();return true;
  });
  box.addView(grid,-1,3*dp(rowHeight));
 }
 void sendSticker(String id){
  EditorInfo info=getCurrentInputEditorInfo();
  InputConnection ic=getCurrentInputConnection();
  if(secret||panel!=4||info==null||ic==null||!isInputViewShown())return;
  if(info.contentMimeTypes!=null)for(String type:info.contentMimeTypes){
   if(type==null||!android.content.ClipDescription.compareMimeTypes("image/webp",type))continue;
   android.net.Uri uri=new android.net.Uri.Builder().scheme("content").authority(Stickers.DIRECT).appendPath(id).build();
   android.content.ClipDescription desc=new android.content.ClipDescription("Figurinha",new String[]{"image/webp"});
   try{
    if(ic.commitContent(new InputContentInfo(uri,desc,null),InputConnection.INPUT_CONTENT_GRANT_READ_URI_PERMISSION,null)){
     stickers.recent(id);return;
    }
   }catch(RuntimeException ignored){}
   break;
  }
  message("Este campo não aceita WebP. Use Gerenciar para adicionar ao WhatsApp.");
 }
 void toolsPanel(){
  if(panel==1||panel==4){mediaPanel();return;}
  LinearLayout nav=row();
  key(nav,"ABC",1,false,()->{panel=0;render();});
  key(nav,"Figurinhas",2.2f,false,()->openMedia(4));
  key(nav,"Emojis",1.4f,false,()->openMedia(1));
  key(nav,"Colar",1.3f,panel==2,()->{panel=2;render();});
  key(nav,"Atalhos",1.5f,panel==3,()->{panel=3;render();});
  key(nav,"Ajustes",1.4f,false,()->startActivity(new Intent(this,Setup.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)));
  LinearLayout controls=row();
  if(panel==2){
   expire();
   key(controls,"Importar texto",2,true,this::importClip);
   key(controls,"Limpar tudo",2,false,()->{history.clear();render();});
  }else key(controls,"Configure os atalhos em Ajustes",1,false,null);
  ScrollView scroll=new ScrollView(this);
  LinearLayout list=new LinearLayout(this);list.setOrientation(1);
  scroll.addView(list);box.addView(scroll,-1,3*dp(rowHeight));
  if(panel==2){
   if(history.isEmpty())key(itemRow(list),"Itens duram 1 h. ★ mantém na sessão.",1,false,null);
   for(Clip item:history){
    LinearLayout r=itemRow(list);
    key(r,item.pinned?"★":"☆",1,false,()->{
     item.pinned=!item.pinned;
     if(!item.pinned){item.until=android.os.SystemClock.elapsedRealtime()+3600000;scheduleExpiry();}
     render();
    });
    pasteKey(r,item.text,item.text);
    key(r,"×",1,false,()->{history.remove(item);render();});
   }
  }else{
   if(shortcuts().isEmpty())key(itemRow(list),"Nenhum atalho salvo",1,false,null);
   for(java.util.Map.Entry<String,String> e:shortcuts().entrySet())
    pasteKey(itemRow(list),e.getKey()+"   "+e.getValue(),e.getValue());
  }
 }
 LinearLayout itemRow(LinearLayout list){
  LinearLayout r=new LinearLayout(this);list.addView(r,-1,dp(rowHeight));return r;
 }
 void pasteKey(LinearLayout r,String label,String value){
  TextView button=key(r,"Texto",6,false,()->{if(!secret){panel=0;insert(value);render();}});
  button.setText(label.trim().isEmpty()?"Espaços ou quebras de linha":label);button.setEllipsize(android.text.TextUtils.TruncateAt.END);
 }
 java.util.Map<String,String> shortcuts(){
  return Typing.shortcuts(prefs().getString("shortcuts","/oi=Olá, tudo bem?"));
 }
 boolean prose;
 String before(int count){
  InputConnection ic=getCurrentInputConnection();
  CharSequence s=ic==null||secret?null:ic.getTextBeforeCursor(count,0);
  return s==null?"":s.toString();
 }
 void space(){
  InputConnection ic=getCurrentInputConnection();
  if(ic==null)return;
  cancel();
  long now=android.os.SystemClock.uptimeMillis();
  Typing.Context current=context();
  if(current!=null){
   String left=current.left;
   if(enabled("period")&&lastSpace!=0&&Typing.period(left.substring(Math.max(0,left.length()-2)),now-lastSpace)
      &&replaceSuffix(ic,1,". "))return;
   int start=left.lastIndexOf('/');
   if(start>=0&&(start==0||Character.isWhitespace(left.charAt(start-1)))){
    String trigger=left.substring(start);
    String value=shortcuts().get(trigger);
    if(value!=null&&replaceSuffix(ic,trigger.length(),value+" "))return;
   }
   if(enabled("auto")){
    String word=current.word();
    String fixed=Typing.correct(word,prefs().getString("words",""));
    if(!fixed.equals(word)&&replaceSuffix(ic,word.length(),fixed+" ")){lastSpace=now;return;}
   }
  }
  insert(" ");
  lastSpace=now;
 }
 void slide(TextView bar){
  if(!enabled("slide"))return;
  final int step=Math.max(1,dp(prefs().getInt("step",14)));
  final int slop=ViewConfiguration.get(this).getScaledTouchSlop();
  bar.setOnTouchListener(new View.OnTouchListener(){
   float origin,initialY;
   boolean moved,aborted;
   public boolean onTouch(View view,MotionEvent event){
    float x=event.getRawX();
    switch(event.getActionMasked()){
     case MotionEvent.ACTION_DOWN:
      origin=x;initialY=event.getRawY();moved=false;aborted=false;press(view);break;
     case MotionEvent.ACTION_MOVE:
      if(aborted)break;
      float dy=event.getRawY()-initialY;
      if(!moved&&Math.abs(dy)>slop&&Math.abs(dy)>Math.abs(x-origin)
         &&(event.getY() < -slop||event.getY()>view.getHeight()+slop)){
       aborted=true;view.setPressed(false);break;
      }
      int delta=Appearance.cursorSteps(x-origin,dy,step,slop,moved);
      if(delta!=0){
       moved=true;lastSpace=0;cancel();
       for(int i=0;i<Math.abs(delta);i++)
        sendDownUpKeyEvents(delta>0?KeyEvent.KEYCODE_DPAD_RIGHT:KeyEvent.KEYCODE_DPAD_LEFT);
       origin+=delta*step;
      }
      break;
     case MotionEvent.ACTION_UP:view.setPressed(false);if(!moved&&!aborted)view.performClick();break;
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
  box=new LinearLayout(this){
   protected void onLayout(boolean changed,int left,int top,int right,int bottom){
    super.onLayout(changed,left,top,right,bottom);
    if(changed&&this==box)requestApplyInsets();
   }
   protected void onSizeChanged(int w,int h,int oldWidth,int oldHeight){
    super.onSizeChanged(w,h,oldWidth,oldHeight);
    if(w!=oldWidth&&this==box)resize(w);
   }
  };
  navigationBottom=0;
  box.setOnApplyWindowInsetsListener((view,insets)->{
   syncNavigation(view,insets);
   return view.onApplyWindowInsets(insets);
  });
  box.setOrientation(1);
  box.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
  applyAppearance();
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
  panel=0;stickerQuery="";searching=false;
  prose=!secret&&type==TYPE_CLASS_TEXT&&(variation==0||variation==TYPE_TEXT_VARIATION_SHORT_MESSAGE||
    variation==TYPE_TEXT_VARIATION_LONG_MESSAGE||variation==TYPE_TEXT_VARIATION_WEB_EDIT_TEXT)&&
    (e.inputType&TYPE_TEXT_FLAG_NO_SUGGESTIONS)==0;
  accents="";lastSpace=0;
  caps=false;
  shift=!secret&&e.initialSelStart==0&&(e.inputType&TYPE_TEXT_FLAG_CAP_SENTENCES)!=0;
  clearBar();
 }
 public void onStartInputView(EditorInfo e,boolean restarting){
  super.onStartInputView(e,restarting);
  pulse=null;
  requestCleanFooter();
  panel=0;accents="";lastSpace=0;render();
 }
 void clearBar(){
  timer.removeCallbacks(pendingRefresh);
  displayedWord="";
  suggestions=null;
  java.util.Arrays.fill(candidates,null);
 }
 public void onWindowShown(){
  super.onWindowShown();
  requestCleanFooter();
 }
 public void onFinishInputView(boolean finishing){cancel();clearBar();super.onFinishInputView(finishing);}
 public void onFinishInput(){cancel();clearBar();super.onFinishInput();}
 public void onDestroy(){cancel();clearBar();timer.removeCallbacksAndMessages(null);history.clear();super.onDestroy();}
 LinearLayout row(){
  LinearLayout r=new LinearLayout(this);
  box.addView(r,-1,dp(rowHeight));
  if(systemRequiresSwitcher&&box.getChildCount()==1){
   TextView switcher=key(r,"Trocar",1.65f,false,()->{
    cancel();
    getSystemService(InputMethodManager.class).showInputMethodPicker();
   });
   switcher.setContentDescription("Trocar teclado");
  }
  return r;
 }
 // Feedback starts on contact. Android still arbitrates click, cancellation and long press.
 private TouchPulse pulse;
 private void press(View view){
  view.setPressed(true);
  if(pulse!=null)pulse.play(view);
 }
 private final View.OnTouchListener feedback=(view,event)->{
  if(event.getActionMasked()==MotionEvent.ACTION_DOWN)press(view);
  return false;
 };
 // Draw the gap inside the button so taps between key faces still register.
 void mount(LinearLayout row,View view,float weight,boolean selected,boolean utility,Runnable action){
  boolean bar=row==box.getChildAt(0)||row==suggestions;
  boolean contrast=prefs().getBoolean("contrast",false);
  GradientDrawable face=new GradientDrawable();
  int fill=selected?colors.accent:contrast?(colors.light?colors.normal:colors.utility):utility?colors.utility:colors.normal;
  if(bar&&!selected&&!utility)fill=colors.background;
  face.setColor(new android.content.res.ColorStateList(
   new int[][]{new int[]{android.R.attr.state_pressed},new int[0]},
   new int[]{selected?colors.activePressed:colors.pressed,fill}));
  if(!selected&&contrast&&action!=null)face.setStroke(dp(1),colors.outline);
  boolean space=view instanceof TextView&&"espaço".contentEquals(((TextView)view).getText());
  face.setCornerRadius(dp(space?rowHeight/2:bar?(selected?10:28):prefs().getInt("radius",10)));
  int vertical=dp(bar?5:3);
  view.setBackground(new android.graphics.drawable.InsetDrawable(face,dp(2),vertical,dp(2),vertical));
  view.setPadding(dp(3),0,dp(3),0);
  row.addView(view,new LinearLayout.LayoutParams(0,-1,weight));
  if(action!=null){
   view.setOnClickListener(v->action.run());
   // A scroll through saved items should not vibrate for every touched row.
   if(!(row.getParent() instanceof LinearLayout && row.getParent().getParent() instanceof ScrollView))
    view.setOnTouchListener(feedback);
  }
 }
 ImageButton icon(LinearLayout row,int resource,String label,float weight,boolean selected,Runnable action){
  ImageButton button=new ImageButton(this,null,0);
  button.setImageResource(resource);
  button.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
  button.setColorFilter(selected?colors.onAccent:colors.text);
  button.setContentDescription(label);
  mount(row,button,weight,selected,true,action);
  return button;
 }
 TextView key(LinearLayout row,String label,float weight,boolean selected,Runnable action){
  TextView t=new TextView(this);
  boolean bar=row==box.getChildAt(0)||row==suggestions;
  boolean space=label.equals("espaço");
  boolean utility=!bar&&label.length()>1;
  t.setText(label);
  t.setGravity(Gravity.CENTER);
  t.setSingleLine();
  t.setIncludeFontPadding(false);
  t.setEllipsize(android.text.TextUtils.TruncateAt.END);
  t.setTextColor(selected?colors.onAccent:space||action==null?colors.muted:colors.text);
  int size=label.length()==1?prefs().getInt("size",21):space?14:15;
  t.setTextSize(android.util.TypedValue.COMPLEX_UNIT_DIP,size);
  if((label.length()>1&&action!=null)||(label.length()==1&&panel==0))
   t.setAutoSizeTextTypeUniformWithConfiguration(10,size,1,android.util.TypedValue.COMPLEX_UNIT_DIP);
  if(selected)t.setTypeface(android.graphics.Typeface.create("sans-serif-medium",0));
  mount(row,t,weight,selected,utility,action);
  return t;
 }
 void letters(LinearLayout r,String line){
  for(char c:line.toCharArray()){
   String s=String.valueOf(shift&&page!=1?Character.toUpperCase(c):c);
   TextView letter=key(r,s,1,false,()->insert(s));
   String variants=Typing.accents(s);
   if(enabled("hold")&&!variants.isEmpty())letter.setOnLongClickListener(v->{
    cancel();accents=variants;render();return true;
   });
  }
 }
 void render(){
  if(box==null)return;
  applyAppearance();
  int speed=TouchSpeed.mode(prefs().getBoolean(TouchSpeed.CUSTOM,false),prefs().getInt(TouchSpeed.KEY,TouchSpeed.DEFAULT));
  if(!enabled("buzz"))pulse=null;
  else if(pulse==null||pulse.level!=speed)pulse=new TouchPulse(this,speed);
  clearBar();
  box.removeAllViews();suggestions=null;
  if(panel!=0&&!secret){toolsPanel();return;}
  LinearLayout r=row();
  if(active()){
   key(r,"Cancelar",2.5f,false,this::cancel);
   status=key(r,continuing?"Ditado contínuo":"Ouvindo…",5,false,null);
   status.setEllipsize(android.text.TextUtils.TruncateAt.START);
   status.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
   key(r,"Parar",2.5f,true,this::finishPhrase);
  }else if(!accents.isEmpty()){
   for(char option:accents.toCharArray()){
    String choice=String.valueOf(option);
    key(r,choice,1,false,()->{accents="";insert(choice);render();});
   }
   key(r,"×",1,false,()->{accents="";render();});
  }else{
   if(secret){
    status=key(r,"Senha",10,false,null);
   }else{
    icon(r,R.drawable.smile,"Emojis e figurinhas",1.5f,false,()->openMedia(1));
    suggestions=new LinearLayout(this);
    r.addView(suggestions,new LinearLayout.LayoutParams(0,-1,6.7f));
    populateBar();
    icon(r,R.drawable.mic,"Ditar",1.8f,true,this::listen);
   }
  }
  letters(row(),page==1?"1234567890":page==2?"áàâãéêíóôõ":"qwertyuiop");
  letters(row(),page==1?"@#$%&-+()/":page==2?"úüçñèìòù":"asdfghjklç");
  r=row();
  View up=page==1?key(r,"áê",1.5f,false,()->{page=2;render();}):
   icon(r,caps?R.drawable.caps:R.drawable.shift,caps?"Maiúsculas fixas":"Maiúsculas",1.5f,shift,
    ()->{shift=!shift;caps=false;render();});
  up.setOnLongClickListener(v->{caps=shift=true;page=0;render();return true;});
  letters(r,page==1?"*=:;!?_":page==2?"'’-!?/@":"zxcvbnm");
  ImageButton del=icon(r,R.drawable.erase,"Apagar",1.5f,false,this::erase);
  del.setOnLongClickListener(v->{
   v.post(new Runnable(){public void run(){if(v.isPressed()&&v.isAttachedToWindow()){erase();v.postDelayed(this,75);}}});
   return true;
  });
  r=row();
  key(r,page==0?"?123":"ABC",Appearance.EDGE,false,()->{page=page==0?1:0;render();});
  TextView comma=key(r,",",1,false,()->insert(","));
  if(!secret){
   comma.setContentDescription("Vírgula. Segure para abrir o menu de ferramentas");
   comma.setOnLongClickListener(v->{
    cancel();accents="";panel=2;render();return true;
   });
  }
  TextView spacebar=key(r,"espaço",Appearance.SPACE,false,this::space);
  spacebar.setContentDescription(enabled("slide")?"Espaço. Deslize para mover o cursor":"Espaço");
  slide(spacebar);
  letters(r,".");
  String action=returnLabel(getCurrentInputEditorInfo());
  if(action==null)icon(r,R.drawable.enter,"Retorno",Appearance.EDGE,false,this::enter);
  else key(r,action,Appearance.EDGE,false,this::enter);
 }
 boolean multiline(EditorInfo e){
  return e!=null&&(e.inputType&TYPE_MASK_CLASS)==TYPE_CLASS_TEXT&&
   (e.inputType&TYPE_TEXT_FLAG_MULTI_LINE)!=0;
 }
 String returnLabel(EditorInfo e){
  if(e==null||multiline(e)||(e.imeOptions&EditorInfo.IME_FLAG_NO_ENTER_ACTION)!=0)return null;
  switch(e.imeOptions&EditorInfo.IME_MASK_ACTION){
   case EditorInfo.IME_ACTION_SEARCH:return "Buscar";
   case EditorInfo.IME_ACTION_SEND:return "Enviar";
   case EditorInfo.IME_ACTION_DONE:return "OK";
   case EditorInfo.IME_ACTION_NEXT:return "Próximo";
   case EditorInfo.IME_ACTION_PREVIOUS:return "Anterior";
   case EditorInfo.IME_ACTION_GO:return "Ir";
   default:return null;
  }
 }
 void enter(){
  cancel();
  EditorInfo e=getCurrentInputEditorInfo();
  if(multiline(e)){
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
  scheduleRefresh();
 }
 void insert(String s){
  lastSpace=0;
  if(!accents.isEmpty()){accents="";render();}
  cancel();
  InputConnection ic=getCurrentInputConnection();
  if(ic!=null)ic.commitText(s,1);
  if(shift&&!caps||page==2){shift=caps;if(page==2)page=0;render();}
  else scheduleRefresh();
 }
 boolean continuing,stopping;
 final Runnable resumeVoice=()->{
  if(continuing&&!secret&&isInputViewShown())listen();
  else cancel();
 };
 final Runnable timeout=()->{cancel();message("Tempo de espera esgotado");};
 boolean active(){return voice!=null||continuing;}
 void releaseVoice(){
  timer.removeCallbacks(timeout);
  SpeechRecognizer old=voice;voice=null;
  if(old!=null){
   try{old.cancel();}finally{old.destroy();}
  }
 }
 void cancel(){
  if(!active())return;
  timer.removeCallbacks(resumeVoice);
  continuing=false;stopping=false;
  releaseVoice();render();
 }
 void finishPhrase(){
  if(voice==null){cancel();return;}
  if(stopping)return;
  stopping=true;continuing=false;
  status.setText("Finalizando…");
  timer.postDelayed(timeout,8000);
  try{voice.stopListening();}catch(RuntimeException ex){cancel();}
 }
 void message(String text){Toast.makeText(this,text,Toast.LENGTH_SHORT).show();}
 String transcript(Bundle data){
  ArrayList<String> list=data==null?null:data.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
  return list==null||list.isEmpty()||list.get(0)==null?"":list.get(0).trim();
 }
 void listen(){
  if(secret||voice!=null)return;
  if(checkSelfPermission("android.permission.RECORD_AUDIO")!=0){
   cancel();message("Autorize o microfone no app Dita.");
   startActivity(new Intent(this,Setup.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));return;
  }
  if(!SpeechRecognizer.isRecognitionAvailable(this)){cancel();message("Ative um serviço de voz no Android.");return;}
  try{
   final SpeechRecognizer session=SpeechRecognizer.createSpeechRecognizer(this);
   voice=session;stopping=false;
   continuing=prefs().getBoolean("continuous",false);
   render();
   session.setRecognitionListener(new RecognitionListener(){
    public void onReadyForSpeech(Bundle b){}
    public void onBeginningOfSpeech(){}
    public void onRmsChanged(float v){}
    public void onBufferReceived(byte[] b){}
    public void onEvent(int e,Bundle b){}
    public void onPartialResults(Bundle b){
     if(voice!=session||secret||stopping)return;
     String preview=transcript(b);
     if(!preview.isEmpty())status.setText(preview);
    }
    public void onEndOfSpeech(){
     if(voice==session&&!stopping)timer.postDelayed(timeout,15000);
    }
    public void onError(int code){
     if(voice!=session)return;
     cancel();
     message(code==2||code==1?"Verifique a conexão.":code==9?"Verifique o microfone.":"Ditado encerrado ("+code+").");
    }
    public void onResults(Bundle b){
     if(voice!=session||secret)return;
     String result=transcript(b);
     InputConnection ic=getCurrentInputConnection();
     if(result.isEmpty()||ic==null||!isInputViewShown()){cancel();return;}
     String text=Typing.join(before(1),result);
     releaseVoice();
     if(!ic.commitText(text,1))continuing=false;
     lastSpace=0;shift=caps;
     render();
     if(continuing)timer.postDelayed(resumeVoice,350);
    }
   });
   session.startListening(new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
    .putExtra(RecognizerIntent.EXTRA_LANGUAGE,"pt-BR")
    .putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS,true)
    .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,RecognizerIntent.LANGUAGE_MODEL_FREE_FORM));
  }catch(RuntimeException e){cancel();message("Serviço de voz indisponível.");}
 }
}
