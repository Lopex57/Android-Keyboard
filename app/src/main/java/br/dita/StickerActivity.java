package br.dita;
import android.app.*;
import android.content.*;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Bundle;
import android.text.*;
import android.view.*;
import android.widget.*;
import java.util.*;

public class StickerActivity extends Activity {
 Stickers store;
 Appearance colors;
 LinearLayout box,grid;
 EditText search;
 TextView publish;
 final ArrayList<String> selected=new ArrayList<>();
 boolean alive(){return !isFinishing()&&!isDestroyed();}
 int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
 void notice(String s){Toast.makeText(this,s,Toast.LENGTH_LONG).show();}
 TextView text(LinearLayout parent,String label,int size){
  TextView t=new TextView(this);t.setText(label);t.setTextSize(size);t.setTextColor(colors.text);
  t.setPadding(dp(6),dp(8),dp(6),dp(8));parent.addView(t);return t;
 }
 Button button(LinearLayout parent,String s,Runnable action){
  Button b=new Button(this);b.setText(s);b.setAllCaps(false);b.setOnClickListener(v->action.run());
  parent.addView(b,-1,-2);return b;
 }
 protected void onCreate(Bundle state){
  super.onCreate(state);
  store=new Stickers(this);
  colors=new Appearance(getSharedPreferences("dita",0).getString("theme","dark"),(getResources().getConfiguration().uiMode&48)==32);
  setTheme(colors.light?android.R.style.Theme_Material_Light_NoActionBar:android.R.style.Theme_Material_NoActionBar);
  ScrollView page=new ScrollView(this);page.setBackgroundColor(colors.background);
  box=new LinearLayout(this);box.setOrientation(1);box.setPadding(dp(16),dp(48),dp(16),dp(48));
  page.addView(box);setContentView(page);
  text(box,"Minhas figurinhas",26);
  button(box,"＋ Criar da galeria",this::pick);
  button(box,"Meus pacotes do WhatsApp",this::packs);
  text(box,"Selecione de 3 a 30 para criar um pacote. Segure para editar, favoritar ou excluir.",14);
  publish=button(box,"Adicionar ao WhatsApp",this::createPack);
  search=new EditText(this);search.setHint("Pesquisar figurinhas");search.setSingleLine();
  box.addView(search);
  grid=new LinearLayout(this);grid.setOrientation(1);box.addView(grid);
  search.addTextChangedListener(new TextWatcher(){
   public void beforeTextChanged(CharSequence s,int a,int b,int c){}
   public void onTextChanged(CharSequence s,int a,int b,int c){}
   public void afterTextChanged(Editable e){refresh();}
  });
  refresh();
  if(state==null&&getIntent().getBooleanExtra("pick",false))pick();
 }
 void refresh(){
  grid.removeAllViews();
  publish.setText("Adicionar ao WhatsApp · "+selected.size()+"/30");
  publish.setEnabled(StickerRules.packSize(selected.size()));
  int count=0;LinearLayout row=null;
  for(String id:store.filter(0,search.getText().toString())){
   if(count++%4==0){row=new LinearLayout(this);row.setWeightSum(4);grid.addView(row,-1,dp(90));}
   LinearLayout tile=new LinearLayout(this);tile.setOrientation(1);
   row.addView(tile,new LinearLayout.LayoutParams(0,-1,1));
   ImageView image=new ImageView(this);tile.addView(image,-1,dp(60));store.thumb(image,id);
   TextView name=text(tile,(selected.contains(id)?"✓ ":store.star(id)?"★ ":"")+store.name(id),12);
   name.setGravity(17);name.setSingleLine();name.setPadding(0,0,0,0);
   if(selected.contains(id))tile.setBackgroundColor(colors.utility);
   tile.setOnClickListener(v->{
    if(!selected.remove(id)){if(selected.size()==30){notice("Máximo de 30 por pacote");return;}selected.add(id);}
    refresh();
   });
   tile.setOnLongClickListener(v->{edit(id);return true;});
  }
  if(count==0)text(grid,"Nenhuma figurinha encontrada.",15);
 }
 EditText field(String hint,String content){
  EditText input=new EditText(this);input.setHint(hint);input.setSingleLine();
  input.setFilters(new InputFilter[]{new InputFilter.LengthFilter(48)});input.setText(content);
  return input;
 }
 void edit(String id){
  EditText input=field("Nome",store.name(id));
  new AlertDialog.Builder(this).setTitle("Editar figurinha").setView(input)
   .setPositiveButton("Salvar",(d,i)->{
    String name=input.getText().toString().trim();
    if(!name.isEmpty())store.data.edit().putString("label."+id,name).apply();refresh();
   }).setNeutralButton(store.star(id)?"Desfavoritar":"Favoritar",(d,i)->{store.toggle(id);refresh();})
   .setNegativeButton("Excluir",(d,i)->new AlertDialog.Builder(this).setMessage("Excluir do Dita?")
     .setPositiveButton("Excluir",(a,b)->{if(!store.remove(id))notice("Remova primeiro o pacote que usa esta figurinha.");
      else{selected.remove(id);refresh();}}).setNegativeButton("Cancelar",null).show()).show();
 }
 void pick(){
  Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE)
   .setType("image/*").putExtra(Intent.EXTRA_ALLOW_MULTIPLE,true);
  try{startActivityForResult(i,7);}catch(ActivityNotFoundException ex){notice("Não há seletor de imagens disponível.");}
 }
 protected void onActivityResult(int code,int result,Intent data){
  super.onActivityResult(code,result,data);
  if(code==8){
   if(result==RESULT_OK)notice("Pacote adicionado ao WhatsApp.");
   else notice("Inclusão não confirmada. Confira Meus pacotes para tentar de novo ou excluir.");
   return;
  }
  if(code!=7||result!=RESULT_OK||data==null)return;
  ArrayList<Uri> sources=new ArrayList<>();
  if(data.getClipData()!=null){
   ClipData clips=data.getClipData();
   if(clips.getItemCount()>30){notice("Escolha até 30 imagens por vez.");return;}
   for(int i=0;i<clips.getItemCount();i++)sources.add(clips.getItemAt(i).getUri());
  }else if(data.getData()!=null)sources.add(data.getData());
  if(sources.isEmpty()||sources.size()>30){notice("Escolha até 30 imagens por vez.");return;}
  Stickers.worker.execute(()->{
   try{
    Bitmap first=Stickers.read(getContentResolver(),sources.get(0));
    runOnUiThread(()->{if(alive())preview(sources,first);});
   }catch(Exception e){runOnUiThread(()->notice("Não consegui ler a imagem."));}
  });
 }
 void preview(List<Uri> sources,Bitmap first){
  LinearLayout frame=new LinearLayout(this);frame.setOrientation(1);frame.setPadding(dp(16),0,dp(16),0);
  ImageView sample=new ImageView(this);frame.addView(sample,-1,dp(160));
  EditText label=field("Nome para busca","");frame.addView(label);
  Spinner style=new Spinner(this);
  style.setAdapter(new ArrayAdapter<>(this,android.R.layout.simple_spinner_dropdown_item,new String[]{"Inteira","Quadrada","Circular"}));
  frame.addView(style);
  style.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener(){
   public void onItemSelected(AdapterView<?> a,View v,int n,long id){sample.setImageBitmap(Stickers.draw(first,n));}
   public void onNothingSelected(AdapterView<?> a){}
  });
  text(frame,"O formato vale para todas as imagens. Animações serão salvas como imagem estática.",13);
  new AlertDialog.Builder(this).setTitle("Criar · "+sources.size()).setView(frame)
   .setNegativeButton("Cancelar",null).setPositiveButton("Salvar",(dialog,index)->{
    int mode=style.getSelectedItemPosition();
    String name=label.getText().toString().trim();
    importImages(sources,first,mode,name.isEmpty()?"Figurinha":name);
   }).show();
 }
 void importImages(List<Uri> sources,Bitmap first,int mode,String name){
  notice("Preparando figurinhas…");
  Stickers.worker.execute(()->{
   int ok=0;
   for(int i=0;i<sources.size();i++){
    try{
     Bitmap src=i==0?first:Stickers.read(getContentResolver(),sources.get(i));
     store.save(Stickers.draw(src,mode),name+(sources.size()==1?"":" "+(i+1)));ok++;
    }catch(Exception ignored){}
   }
   String message=ok+" de "+sources.size()+" salvas no Dita";
   runOnUiThread(()->{if(alive()){notice(message);search.setText("");refresh();}});
  });
 }
 void createPack(){
  EditText input=field("Nome do pacote","Dita "+(store.list("packs").size()+1));
  new AlertDialog.Builder(this).setTitle("Adicionar pacote").setView(input)
    .setMessage("O WhatsApp terá acesso às "+selected.size()+" figurinhas selecionadas. Confirme a inclusão no WhatsApp.")
    .setPositiveButton("Continuar",(d,i)->{
     String name=input.getText().toString().trim();
     String pack=store.publish(name.isEmpty()?"Dita":name,selected);
     if(pack==null){notice("Confira a seleção e o limite de 10 pacotes.");return;}
     selected.clear();refresh();sendPack(pack);
    }).setNegativeButton("Cancelar",null).show();
 }
 void sendPack(String id){
  Intent intent=new Intent("com.whatsapp.intent.action.ENABLE_STICKER_PACK")
   .putExtra("sticker_pack_id",id).putExtra("sticker_pack_authority",Stickers.WA)
   .putExtra("sticker_pack_name",store.title(id));
  for(String app:new String[]{"com.whatsapp","com.whatsapp.w4b"}){
   try{startActivityForResult(intent.setPackage(app),8);return;}
   catch(ActivityNotFoundException|SecurityException ignored){}
  }
  notice("WhatsApp compatível não encontrado. O pacote ficou salvo no Dita.");
 }
 void packs(){
  List<String> ids=store.list("packs");
  if(ids.isEmpty()){notice("Selecione pelo menos 3 figurinhas para criar seu primeiro pacote.");return;}
  String[] names=new String[ids.size()];
  for(int i=0;i<ids.size();i++)names[i]=store.title(ids.get(i));
  new AlertDialog.Builder(this).setTitle("Meus pacotes").setItems(names,(d,i)->{
   String id=ids.get(i);
   new AlertDialog.Builder(this).setTitle(names[i]).setMessage("Excluir interrompe o acesso ao pacote no Dita. Gerencie cópias já adicionadas também no WhatsApp.")
    .setPositiveButton("Adicionar",(a,b)->sendPack(id)).setNegativeButton("Cancelar",null)
    .setNeutralButton("Excluir do Dita",(a,b)->store.unpublish(id)).show();
  }).show();
 }
}
