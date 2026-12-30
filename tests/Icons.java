package br.dita;

import java.io.File;
import javax.xml.parsers.DocumentBuilderFactory;
import org.w3c.dom.Element;

class Icons {
 public static void main(String[] args) throws Exception {
  for(String name : new String[]{"back","next","wave","look","touch","write","book","bolt","keys","swap","privacy","add","smile","search","sticker","mic","shift","caps","erase","enter"}){
   File file=new File("app/src/main/res/drawable",name+".xml");
   Element vector=DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file).getDocumentElement();
   assert vector.getAttribute("android:width").equals("22dp"):name;
   assert vector.getAttribute("android:height").equals("22dp"):name;
   Element path=(Element) vector.getElementsByTagName("path").item(0);
   assert path.getAttribute("android:pathData").startsWith("M"):name;
   assert Float.parseFloat(path.getAttribute("android:strokeWidth"))>0:name;
   assert path.getAttribute("android:strokeColor").equals("#FFFFFF"):name;
  }
  System.out.println("20 ícones validados");
 }
}
