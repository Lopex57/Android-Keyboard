package br.dita;
import android.app.Activity;
import android.os.Bundle;
import android.content.Intent;
import android.widget.*;
import android.view.inputmethod.InputMethodManager;
public class Setup extends Activity {
 Button mic;
 public void onCreate(Bundle state){
  super.onCreate(state);
  ScrollView page=new ScrollView(this);
  LinearLayout box=new LinearLayout(this);
  box.setOrientation(1);
  int p=(int)(24*getResources().getDisplayMetrics().density);
  box.setPadding(p,p*3,p,p*2);
  page.addView(box);
  setContentView(page);
  TextView title=new TextView(this);
  title.setText("Dita"); title.setTextSize(38); title.setTextColor(0xff125e53);
  box.addView(title);
  TextView info=new TextView(this);
  info.setTextSize(17);
  info.setText("Português do Brasil\n\nToque em Ditar e fale uma frase. Faça uma pausa para inserir o texto. Para desistir, toque em Cancelar.\n\nO Dita não salva o que você digita. O serviço de voz do Android pode enviar áudio para processamento online. O microfone é opcional.\n");
  box.addView(info);
  mic=new Button(this); box.addView(mic);
  mic.setOnClickListener(v->requestPermissions(new String[]{"android.permission.RECORD_AUDIO"},1));
  Button enable=new Button(this); enable.setText("2. Ativar Dita nas configurações"); box.addView(enable);
  enable.setOnClickListener(v->startActivity(new Intent(android.provider.Settings.ACTION_INPUT_METHOD_SETTINGS)));
  Button pick=new Button(this); pick.setText("3. Escolher teclado"); box.addView(pick);
  pick.setOnClickListener(v->getSystemService(InputMethodManager.class).showInputMethodPicker());
  EditText test=new EditText(this); test.setHint("Teste o teclado aqui"); test.setMinLines(2); test.setSaveEnabled(false); box.addView(test);
 }
 public void onResume(){
  super.onResume();
  boolean ok=checkSelfPermission("android.permission.RECORD_AUDIO")==0;
  mic.setEnabled(!ok); mic.setText(ok?"1. Microfone autorizado":"1. Permitir microfone");
 }
}
