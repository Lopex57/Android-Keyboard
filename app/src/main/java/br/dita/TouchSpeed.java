package br.dita;

final class TouchSpeed {
 static final String KEY="touch_speed";
 static final String CUSTOM="custom_touch_pulse";
 static final int SYSTEM=-1;
 static final int DEFAULT=1;
 static int mode(boolean custom,int saved){return custom?clamp(saved):SYSTEM;}
 private static final int[] MILLISECONDS={32,22,14,9,5};
 private static final String[] LABELS={"Muito lenta","Lenta","Média","Rápida","Muito rápida"};
 static int max(){return MILLISECONDS.length-1;}
 static int clamp(int level){return Math.max(0,Math.min(max(),level));}
 static int duration(int level){return MILLISECONDS[clamp(level)];}
 static String label(int level){return LABELS[clamp(level)]+" · "+duration(level)+" ms";}
}
