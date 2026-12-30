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
  if(Math.max(Math.abs(dx),Math.abs(dy))<.31f)return raw;
  float px=x(raw)+dx,py=y(raw)+dy,sx=spread(contactX),sy=spread(contactY);
  double best=cost(dx,dy,sx,sy)-(level==0?.46:level==2?.03:.20);
  char result=raw;
  for(int i=0;i<3;i++){
   if(Math.abs(i-py)>.85f)continue;
   for(int j=0;j<ROWS[i].length();j++){
    char c=ROWS[i].charAt(j);
    float gap=px-j-(i==2?1.5f:0);
    if(c==raw||Math.abs(gap)>.85f)continue;
    double score=cost(gap,py-i,sx,sy);
    if(score<best){best=score;result=c;}
   }
  }
  return result;
 }
}
