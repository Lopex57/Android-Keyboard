package br.dita;

// Coordinates use one letter width and one row height as units.
final class Precision {
 static final String[] ROWS={"qwertyuiop","asdfghjklç","zxcvbnm"};
 static float x(char c){
  for(int i=0;i<3;i++){
   int j=ROWS[i].indexOf(c);
   if(j>=0)return j+(i==2?1.5f:0);
  }
  return -1;
 }
 static int y(char c){
  for(int i=0;i<3;i++)if(ROWS[i].indexOf(c)>=0)return i;
  return -1;
 }
 static float clamp(float n,float max){return Math.max(-max,Math.min(max,n));}
 static float motion(float delta){return clamp(delta,.32f)*.32f;}
 static float spread(float contact){return .26f+.07f*Math.max(0,Math.min(1,contact));}
 // Negative Gaussian log likelihood. Equal priors cancel in the comparison.
 static double cost(float dx,float dy,float sx,float sy){
  return .5*(dx*dx/(sx*sx)+dy*dy/(sy*sy));
 }
 static char choose(char raw,float dx,float dy,float contactX,float contactY,int level){
  return choose(raw,dx,dy,contactX,contactY,level,0);
 }
 static int bit(char c){
  return c=='ç'?1<<26:c>='a'&&c<='z'?1<<(c-'a'):0;
 }
 static int nextLetters(String prefix,String personal){
  if(prefix.length()<2||prefix.length()>32)return 0;
  String start=prefix.toLowerCase(java.util.Locale.ROOT);
  int mask=0;
  for(String word:Typing.COMMON)mask|=continuation(start,word);
  if(!personal.isEmpty())for(String word:personal.toLowerCase(java.util.Locale.ROOT).split("[,\\s]+"))
   mask|=continuation(start,word);
  return mask;
 }
 static int continuation(String start,String word){
  return word.length()>start.length()&&word.startsWith(start)?bit(word.charAt(start.length())):0;
 }
 static char choose(char raw,float dx,float dy,float contactX,float contactY,int level,int mask){
  if(Math.max(Math.abs(dx),Math.abs(dy))<.31f)return raw;
  float px=x(raw)+dx,py=y(raw)+dy,sx=spread(contactX),sy=spread(contactY);
  double best=cost(dx,dy,sx,sy)-(level==0?.46:level==2?.03:.20);
  if((mask&bit(raw))!=0)best-=.72;
  char result=raw;
  for(int i=0;i<3;i++){
   if(Math.abs(i-py)>.85f)continue;
   for(int j=0;j<ROWS[i].length();j++){
    char c=ROWS[i].charAt(j);
    float gap=px-j-(i==2?1.5f:0);
    if(c==raw||Math.abs(gap)>.85f)continue;
    double score=cost(gap,py-i,sx,sy);
    if((mask&bit(c))!=0)score-=.72;
    if(score<best){best=score;result=c;}
   }
  }
  return result;
 }
 // A short-lived sample contains coordinates only. Persist aggregate offsets per half.
 static final class Sample {
  final float px,py;
  final int col,row;
  final long time;
  boolean deleted;
  Sample(char raw,float dx,float dy,char chosen,long time){
   px=x(raw)+dx;py=y(raw)+dy;col=Math.round(2*x(chosen));row=y(chosen);this.time=time;
  }
  boolean replacement(char next,long now){
   float tx=x(next),ty=y(next);
   return deleted&&now>=time&&now-time<=1500&&(col!=2*tx||row!=ty)
     &&Math.abs(col/2f-tx)<=1&&Math.abs(row-ty)<=1&&Math.hypot(px-tx,py-ty)<.85;
  }
 }
 static float adapt(float old,float error){
  return clamp(.82f*old+.18f*clamp(error,.24f),.13f);
 }
}
