package br.dita;

import java.io.*;
import java.util.*;
import java.util.zip.GZIPInputStream;

// Immutable after background loading. Decode only the matching bucket on a lookup.
final class Lexicon {
 private final Map<String,String> index=new HashMap<>();
 Lexicon(InputStream data)throws IOException{
  try(BufferedReader in=new BufferedReader(new InputStreamReader(new GZIPInputStream(data),"UTF-8"))){
   for(String line;(line=in.readLine())!=null;){
    int split=line.indexOf('\t');
    index.put(line.substring(0,split-1),line.substring(split-1));
   }
  }
 }
 void add(String word,Set<String> out){
  if(word.isEmpty()||out.size()>=3)return;
  String prefix=Typing.fold(word);
  for(int n=1;n<=prefix.length();n++){
   String bucket=index.get(prefix.substring(0,n));
   if(bucket==null)return;
   if(n<prefix.length()&&bucket.charAt(0)=='+')continue;
   for(String item:bucket.substring(2).split("\\t")){
    if(!item.equalsIgnoreCase(word)&&(n==prefix.length()||Typing.fold(item).startsWith(prefix)))
     out.add(Typing.casing(word,item));
    if(out.size()>=3)return;
   }
   return;
  }
 }
}
