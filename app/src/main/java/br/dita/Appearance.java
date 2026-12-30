package br.dita;

final class Appearance {
 final boolean light;
 final int background, normal, utility, text, muted, accent, onAccent, pressed, activePressed, outline;
 Appearance(String mode,boolean night){
  light="light".equals(mode)||("system".equals(mode)&&!night);
  background=light?0xffe5e6ea:0xff000000;
  normal=light?0xffffffff:0xff1b1b1d;
  utility=light?0xffc8cad0:0xff303032;
  text=light?0xff101014:0xfffafafa;
  muted=light?0xff393940:0xffc2c2c6;
  accent=light?0xff151518:0xfffafafa;
  onAccent=light?0xffffffff:0xff101010;
  pressed=light?0xffa7aab2:0xff59595f;
  activePressed=light?0xff45454a:0xffbdbdbd;
  outline=light?0xff424249:0xffbbbbbb;
 }
 static int row(int height,boolean landscape){
  int h=Math.max(40,Math.min(72,height));
  return landscape?Math.round(32+(h-40)*0.5f):h;
 }
 static int inset(int width,int percent,int minWidth){
  int bounded=Math.max(80,Math.min(100,percent));
  int target=Math.max(minWidth,Math.round(width*bounded/100f));
  return Math.max(0,(width-target)/2);
 }
}
