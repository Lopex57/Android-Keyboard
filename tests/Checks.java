package br.dita;
class Checks {
 public static void main(String[] args){
  assert Typing.accents("A").contains("Ã");
  assert Typing.accents("e").contains("ê");
  assert Typing.accents("z").isEmpty();
  assert Typing.period("á ",310);
  assert !Typing.period("! ",100);
  assert !Typing.period("a ",600);
  System.out.println("OK");
 }
}
