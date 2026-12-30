package br.dita;
import java.util.Locale;

final class Typing {
 static String accents(String key){
  String choices;
  switch(key.toLowerCase(Locale.ROOT)){
   case "a": choices="áàâã";break;
   case "e": choices="éêè";break;
   case "i": choices="íì";break;
   case "o": choices="óôõò";break;
   case "u": choices="úüù";break;
   case "c": choices="ç";break;
   case "n": choices="ñ";break;
   default:return "";
  }
  return Character.isUpperCase(key.charAt(0))?choices.toUpperCase(Locale.ROOT):choices;
 }
 static boolean period(String before,long elapsed){
  return elapsed>=0&&elapsed<=450&&before.length()==2&&before.endsWith(" ")&&Character.isLetterOrDigit(before.charAt(0));
 }
}
