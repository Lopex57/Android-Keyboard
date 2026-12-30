package br.dita;
import android.app.Activity;
import android.os.Bundle;
import android.content.Intent;
import android.widget.*;
import android.view.inputmethod.InputMethodManager;
import android.graphics.drawable.GradientDrawable;
public class Setup extends Activity {
 TextView mic;
 LinearLayout box;
 int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
 TextView label(String s,int size,int color){
  TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);
  box.addView(t);return t;
 }
 TextView button(String s,boolean main,Runnable action){
  TextView t=label(s,16,main?colors.onAccent:colors.text);
  GradientDrawable bg=new GradientDrawable();bg.setCornerRadius(dp(28));bg.setColor(main?colors.accent:colors.normal);
  t.setBackground(new android.graphics.drawable.RippleDrawable(android.content.res.ColorStateList.valueOf(0x44888888),bg,null));
  t.setGravity(17);t.setMinHeight(dp(52));t.setPadding(dp(10),dp(8),dp(10),dp(8));
  ((LinearLayout.LayoutParams)t.getLayoutParams()).topMargin=dp(12);
  t.setOnClickListener(v->action.run());return t;
 }
 android.content.SharedPreferences prefs(){return getSharedPreferences("dita",MODE_PRIVATE);}
 void toggle(String id,String text){
  Switch option=new Switch(this);
  option.setText(text);option.setTextSize(16);option.setMinHeight(dp(50));
  option.setChecked(prefs().getBoolean(id,!id.equals("continuous")&&!id.equals("contrast")));
  option.setOnCheckedChangeListener((button,value)->prefs().edit().putBoolean(id,value).apply());
  box.addView(option);
 }
 void field(String id,String title,String hint){
  label(title,16,colors.text).setPadding(0,dp(18),0,dp(6));
  EditText edit=new EditText(this);edit.setId(id.equals("words")?111:112);edit.setHint(hint);edit.setText(prefs().getString(id,id.equals("shortcuts")?"/oi=Olá, tudo bem?":""));
  edit.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE|android.text.InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
  edit.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(3000)});
  box.addView(edit);
  button("Salvar",false,()->{
   prefs().edit().putString(id,edit.getText().toString().trim()).apply();
   Toast.makeText(this,"Salvo neste aparelho",Toast.LENGTH_SHORT).show();
  });
 }
 void slider(String id,String title,int min,int max,int initial){
  int value=prefs().getInt(id,initial);
  TextView caption=label(caption(id,title,value),16,colors.text);
  caption.setPadding(0,dp(16),0,dp(4));
  SeekBar slider=new SeekBar(this);
  slider.setContentDescription(title);
  slider.setMax(max-min);slider.setProgress(value-min);
  slider.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
   public void onStartTrackingTouch(SeekBar bar){}
   public void onStopTrackingTouch(SeekBar bar){}
   public void onProgressChanged(SeekBar bar,int progress,boolean user){
    caption.setText(caption(id,title,progress+min));
    if(user){prefs().edit().putInt(id,progress+min).apply();preview();}
   }
  });
  box.addView(slider,-1,dp(44));
 }
 Appearance colors;
 LinearLayout sample;
 void themes(){
  label("Tema",16,colors.text).setPadding(0,dp(10),0,dp(8));
  RadioGroup group=new RadioGroup(this);
  group.setOrientation(LinearLayout.HORIZONTAL);
  String[] names={"Sistema","Claro","Escuro"};
  String[] modes={"system","light","dark"};
  String current=prefs().getString("theme","dark");
  for(int i=0;i<names.length;i++){
   RadioButton tab=new RadioButton(this);
   tab.setId(120+i);
   tab.setButtonDrawable((android.graphics.drawable.Drawable)null);
   tab.setGravity(17);tab.setText(names[i]);tab.setTextSize(15);
   tab.setPadding(dp(2),0,dp(2),0);
   boolean selected=current.equals(modes[i]);
   GradientDrawable bg=new GradientDrawable();
   bg.setCornerRadius(dp(14));bg.setColor(selected?colors.accent:colors.normal);
   tab.setBackground(bg);tab.setTextColor(selected?colors.onAccent:colors.text);
   RadioGroup.LayoutParams params=new RadioGroup.LayoutParams(0,dp(46),1);
   params.setMargins(dp(2),0,dp(2),0);group.addView(tab,params);
   if(selected)group.check(tab.getId());
  }
  group.setOnCheckedChangeListener((g,id)->{
   if(id<120||id>122||modes[id-120].equals(current))return;
   prefs().edit().putString("theme",modes[id-120]).apply();
   recreate();
  });
  box.addView(group);
  label("Sistema acompanha o modo claro ou escuro do Android.",14,colors.muted).setPadding(0,dp(8),0,dp(10));
 }
 void preview(){
  if(sample==null)return;
  int h=Appearance.row(prefs().getInt("height",52),getResources().getConfiguration().orientation==2);
  int width=prefs().getInt("width",100);
  int pad=Appearance.inset(sample.getWidth(),width,0);
  sample.setPadding(pad,dp(4),pad,dp(4));
  for(int i=0;i<sample.getChildCount();i++){
   TextView t=(TextView)sample.getChildAt(i);
   t.getLayoutParams().height=dp(h)-dp(6);
   t.setTextSize(android.util.TypedValue.COMPLEX_UNIT_DIP,prefs().getInt("size",21));
   GradientDrawable bg=new GradientDrawable();bg.setColor(colors.normal);
   bg.setCornerRadius(dp(prefs().getInt("radius",10)));
   t.setBackground(bg);
  }
  sample.requestLayout();
 }
 void dimensions(){
  label("Tamanho do teclado",19,colors.text).setPadding(0,dp(16),0,dp(8));
  sample=new LinearLayout(this);
  sample.setImportantForAccessibility(android.view.View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
  for(char c:"asdfghj".toCharArray()){
   TextView t=new TextView(this);t.setText(String.valueOf(c));t.setTextColor(colors.text);
   t.setGravity(17);t.setIncludeFontPadding(false);
   LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,dp(46),1);
   lp.setMargins(dp(2),dp(3),dp(2),dp(3));sample.addView(t,lp);
  }
  box.addView(sample);
  sample.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,or,ob)->{if(r-l!=or-ol)preview();});
  preview();
  slider("height","Altura",40,72,52);
  slider("width","Largura",80,100,100);
  label("A largura mínima depende da tela. Reabra o teclado para aplicar os ajustes.",14,colors.muted);
  button("Restaurar tamanho padrão",false,()->{
   prefs().edit().remove("height").remove("width").apply();
   recreate();
  });
 }
 String caption(String id,String text,int n){
  if(id.equals("height"))return text+" · "+Math.round(n*100f/52)+"%";
  return text+" · "+n+(id.equals("width")?"%":"");
 }
 void touchSettings(){
  Switch vibration=new Switch(this);
  vibration.setText("Vibrar ao tocar");vibration.setTextSize(16);vibration.setMinHeight(dp(50));
  vibration.setChecked(prefs().getBoolean("buzz",true));
  box.addView(vibration);
  Switch custom=new Switch(this);
  custom.setText("Personalizar duração");custom.setTextSize(16);custom.setMinHeight(dp(48));
  custom.setChecked(prefs().getBoolean(TouchSpeed.CUSTOM,false));box.addView(custom);
  int current=TouchSpeed.clamp(prefs().getInt(TouchSpeed.KEY,TouchSpeed.DEFAULT));
  LinearLayout controls=new LinearLayout(this);
  controls.setOrientation(LinearLayout.VERTICAL);
  TextView caption=label("Velocidade tátil",16,colors.text);
  TextView level=new TextView(this);
  level.setTextSize(15);level.setTextColor(colors.muted);level.setText(TouchSpeed.label(current));
  controls.addView(level);
  SeekBar slider=new SeekBar(this);
  slider.setMax(TouchSpeed.max());slider.setProgress(current);
  slider.setContentDescription("Velocidade tátil · "+TouchSpeed.label(current));
  slider.setHapticFeedbackEnabled(false);
  controls.addView(slider,-1,dp(44));
  box.addView(controls);
  TextView hint=label("",14,colors.muted);
  TextView test=button("Testar vibração",false,()->{
   if(!vibration.isChecked())return;
   int mode=TouchSpeed.mode(custom.isChecked(),slider.getProgress());
   boolean requested=new TouchPulse(this,mode).play(vibration);
   if(!requested)hint.setText("O Android não ativou a vibração. Confira a resposta tátil nas configurações de som e vibração do aparelho.");
   else if(custom.isChecked())hint.setText("Se não sentir o pulso, mova o controle para a esquerda ou desative Personalizar duração.");
   else hint.setText("Se não sentir o toque, confira a vibração do teclado no Android ou teste uma duração de 32 ms.");
  });
  hint.setPadding(0,dp(10),0,dp(12));
  slider.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
   public void onStartTrackingTouch(SeekBar bar){}
   public void onStopTrackingTouch(SeekBar bar){}
   public void onProgressChanged(SeekBar bar,int value,boolean user){
    level.setText(TouchSpeed.label(value));
    bar.setContentDescription("Velocidade tátil · "+TouchSpeed.label(value));
    if(user&&vibration.isChecked()&&custom.isChecked()){
     prefs().edit().putInt(TouchSpeed.KEY,value).apply();
     new TouchPulse(Setup.this,value).play(level);
    }
   }
  });
  Runnable update=()->{
   int visibility=vibration.isChecked()?android.view.View.VISIBLE:android.view.View.GONE;
   custom.setVisibility(visibility);test.setVisibility(visibility);hint.setVisibility(visibility);
   caption.setVisibility(custom.isChecked()?visibility:android.view.View.GONE);
   controls.setVisibility(caption.getVisibility());
   hint.setText(custom.isChecked()?"À esquerda, o pulso dura mais. Pulsos curtos podem ser imperceptíveis.":"Usando a vibração nativa do Android.");
  };
  custom.setOnCheckedChangeListener((button,on)->{
   prefs().edit().putBoolean(TouchSpeed.CUSTOM,on).apply();update.run();
  });
  vibration.setOnCheckedChangeListener((button,on)->{
   prefs().edit().putBoolean("buzz",on).apply();update.run();
  });
  update.run();
 }
 void settings(){
  label("Aparência",22,colors.text).setPadding(0,dp(30),0,dp(8));
  themes();
  dimensions();
  toggle("contrast","Alto contraste");
  slider("size","Tamanho das letras",16,26,21);
  slider("radius","Cantos arredondados",0,22,10);
  label("Gestos",22,colors.text).setPadding(0,dp(22),0,dp(8));
  touchSettings();
  toggle("period","Ponto com dois espaços");
  toggle("slide","Mover o cursor pelo espaço");
  slider("step","Distância por caractere",8,28,14);
  toggle("hold","Acentos ao segurar");
  label("Escrita e voz",22,colors.text).setPadding(0,dp(22),0,dp(8));
 }
 public void onCreate(Bundle state){
  boolean night=(getResources().getConfiguration().uiMode&android.content.res.Configuration.UI_MODE_NIGHT_MASK)==android.content.res.Configuration.UI_MODE_NIGHT_YES;
  colors=new Appearance(prefs().getString("theme","dark"),night);
  setTheme(colors.light?android.R.style.Theme_Material_Light_NoActionBar:android.R.style.Theme_Material_NoActionBar);
  super.onCreate(state);
  ScrollView page=new ScrollView(this); page.setId(115);page.setBackgroundColor(colors.light?0xfff4f4f7:colors.background);
  box=new LinearLayout(this);box.setOrientation(1);
  box.setPadding(dp(24),dp(68),dp(24),dp(44));page.addView(box);setContentView(page);
  label("Dita",34,colors.text);
  label("Português do Brasil",16,colors.muted).setPadding(0,dp(6),0,dp(20));
  mic=button("Permitir microfone",false,()->requestPermissions(new String[]{"android.permission.RECORD_AUDIO"},1));
  button("Ativar Dita nas configurações",false,()->startActivity(new Intent(android.provider.Settings.ACTION_INPUT_METHOD_SETTINGS)));
  button("Escolher teclado",true,()->getSystemService(InputMethodManager.class).showInputMethodPicker());
  settings();
  button("Minhas figurinhas",false,()->startActivity(new Intent(this,StickerActivity.class)));
  toggle("continuous","Ditado contínuo");
  label("Reinicia o microfone após cada frase até parar, sair do campo ou ocorrer um erro.",14,colors.muted);
  toggle("auto","Correção automática");
  toggle("suggest","Sugestões");
  field("words","Dicionário pessoal","Separe as palavras por vírgula");
  field("shortcuts","Atalhos · um por linha","/oi=Olá, tudo bem?");
  label("Teste o teclado",21,colors.text).setPadding(0,dp(36),0,dp(8));
  EditText test=new EditText(this);test.setHint("Digite ou toque em Ditar");test.setMinLines(3);test.setSaveEnabled(false);
  test.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE);
  test.setBackgroundColor(colors.normal);test.setPadding(dp(14),dp(12),dp(14),dp(12));box.addView(test);
  label("Faça uma pausa para inserir a frase. Use Enter para começar outra linha.\n\nO microfone é opcional. O histórico importado fica em memória. Atalhos e palavras pessoais ficam no aparelho. O serviço de voz do Android pode processar o áudio online.",15,colors.muted).setPadding(0,dp(20),0,0);
 }
 public void onResume(){
  super.onResume();
  boolean ok=checkSelfPermission("android.permission.RECORD_AUDIO")==0;
  mic.setEnabled(!ok);mic.setText(ok?"Microfone autorizado":"Permitir microfone");
 }
}
