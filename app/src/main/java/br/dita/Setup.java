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
  TextView t=label(s,16,main?0xff000000:0xffffffff);
  GradientDrawable bg=new GradientDrawable();bg.setCornerRadius(dp(28));bg.setColor(main?0xffffffff:0xff1d1d1d);
  t.setBackground(new android.graphics.drawable.RippleDrawable(android.content.res.ColorStateList.valueOf(0x44888888),bg,null));
  t.setGravity(17);t.setMinHeight(dp(52));t.setPadding(dp(10),dp(8),dp(10),dp(8));
  ((LinearLayout.LayoutParams)t.getLayoutParams()).topMargin=dp(12);
  t.setOnClickListener(v->action.run());return t;
 }
 android.content.SharedPreferences prefs(){return getSharedPreferences("dita",MODE_PRIVATE);}
 void toggle(String id,String text){
  Switch option=new Switch(this);
  option.setText(text);option.setTextSize(16);option.setMinHeight(dp(50));
  option.setChecked(prefs().getBoolean(id,!id.equals("continuous")));
  option.setOnCheckedChangeListener((button,value)->prefs().edit().putBoolean(id,value).apply());
  box.addView(option);
 }
 void field(String id,String title,String hint){
  label(title,16,-1).setPadding(0,dp(18),0,dp(6));
  EditText edit=new EditText(this);edit.setHint(hint);edit.setText(prefs().getString(id,id.equals("shortcuts")?"/oi=Olá, tudo bem?":""));
  edit.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE|android.text.InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
  edit.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(3000)});
  box.addView(edit);
  button("Salvar",false,()->{
   prefs().edit().putString(id,edit.getText().toString().trim()).apply();
   Toast.makeText(this,"Salvo neste aparelho",Toast.LENGTH_SHORT).show();
  });
 }
 public void onCreate(Bundle state){
  super.onCreate(state);
  ScrollView page=new ScrollView(this); page.setBackgroundColor(0xff000000);
  box=new LinearLayout(this);box.setOrientation(1);
  box.setPadding(dp(24),dp(68),dp(24),dp(44));page.addView(box);setContentView(page);
  label("Dita",34,-1);
  label("Português do Brasil",16,0xffbbbbbb).setPadding(0,dp(6),0,dp(20));
  mic=button("Permitir microfone",false,()->requestPermissions(new String[]{"android.permission.RECORD_AUDIO"},1));
  button("Ativar Dita nas configurações",false,()->startActivity(new Intent(android.provider.Settings.ACTION_INPUT_METHOD_SETTINGS)));
  button("Escolher teclado",true,()->getSystemService(InputMethodManager.class).showInputMethodPicker());
  toggle("continuous","Ditado contínuo");
  label("Reinicia o microfone após cada frase até parar, sair do campo ou ocorrer um erro.",14,0xffbbbbbb);
  toggle("auto","Correção automática");
  toggle("suggest","Sugestões");
  field("words","Dicionário pessoal","Separe as palavras por vírgula");
  field("shortcuts","Atalhos · um por linha","/oi=Olá, tudo bem?");
  label("Teste o teclado",21,-1).setPadding(0,dp(36),0,dp(8));
  EditText test=new EditText(this);test.setHint("Digite ou toque em Ditar");test.setMinLines(3);test.setSaveEnabled(false);
  test.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE);
  test.setBackgroundColor(0xff191919);test.setPadding(dp(14),dp(12),dp(14),dp(12));box.addView(test);
  label("Faça uma pausa para inserir a frase. Use Enter para começar outra linha.\n\nO microfone é opcional. O histórico importado fica em memória. Atalhos e palavras pessoais ficam no aparelho. O serviço de voz do Android pode processar o áudio online.",15,0xffbbbbbb).setPadding(0,dp(20),0,0);
 }
 public void onResume(){
  super.onResume();
  boolean ok=checkSelfPermission("android.permission.RECORD_AUDIO")==0;
  mic.setEnabled(!ok);mic.setText(ok?"Microfone autorizado":"Permitir microfone");
 }
}
