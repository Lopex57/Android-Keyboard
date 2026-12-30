package br.dita;
class Checks {
 public static void main(String[] args){
  assert Typing.accents("A").contains("Ã");
  assert Typing.accents("e").contains("ê");
  assert Typing.accents("z").isEmpty();
  assert Typing.period("á ",310);
  assert !Typing.period("! ",100);
  assert !Typing.period("a ",600);
  assert Typing.correct("Voce","").equals("Você");
  assert Typing.correct("nao","nao").equals("nao");
  assert Typing.word("oi, amanhã").equals("amanhã");
  assert Typing.word("eu@site").isEmpty();
  assert Typing.suggest("Di","Dita").contains("Dita");
  assert Typing.suggest("v","").size()==3;
  assert Typing.shortcuts("/ola=Bom dia\nruim\n/a=a=b").get("/a").equals("a=b");
  assert Typing.shortcuts("/oi=\nsem=valor").isEmpty();
  assert Typing.join("!","Oi").equals(" Oi");
  assert Typing.join(" ","Olá").equals("Olá");
  assert Typing.join("a",",").equals(",");
  assert Typing.height(52,true)==38;
  assert Typing.height(100,false)==64;
  assert Typing.height(0,false)==44;
  assert Typing.height(64,true)==44;
  assert Typing.context("oi voce",7,7).word().equals("voce");
  assert Typing.context("café",2,2).word().isEmpty();
  assert Typing.context("teste",0,5)==null;
  assert Typing.context("abc",-1,-1)==null;
  assert Typing.context("abc",4,4)==null;
  assert Typing.context("abc!",3,3).word().equals("abc");
  assert Typing.context("",0,0).word().isEmpty();
  assert Typing.suggest("na","").contains("não");
  assert Typing.suggest("Voce","").iterator().next().equals("Você");
  System.out.println("OK");
 }
}
