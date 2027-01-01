package com.xz1.transferspace;
import java.util.*;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;import java.util.function.Function;
/** Sequential independent transfers; stop after the current item, never automatically retry an ambiguous send. */
final class BatchSend {
 static final int MAX_ITEMS=32;
 enum State {CONFIRMED,FAILED,UNCONFIRMED,NOT_SENT}
 static final class Outcome {
  final String name,detail;final State state;
  Outcome(String n,State s,String d){name=n;state=s;detail=d;}
 }
 static final class Failure extends Exception {
  final Outcome outcome;
  Failure(String name,boolean attempted,String detail){super(detail);outcome=new Outcome(name,attempted?State.UNCONFIRMED:State.FAILED,detail);}
 }
 interface Step<T>{Outcome send(T item,int current,int total)throws Failure;}
 static <T> List<T> selection(Collection<T> items){LinkedHashSet<T> unique=new LinkedHashSet<>(items);if(unique.contains(null)||unique.isEmpty()||unique.size()>MAX_ITEMS)throw new IllegalArgumentException("一次请选择 1–"+MAX_ITEMS+" 个文件");return new ArrayList<>(unique);}
 static <T> List<Outcome> run(List<T> items,BooleanSupplier stopped,Step<T> step,Function<T,String> describe,Consumer<Outcome> done){
  List<Outcome> results=new ArrayList<>();boolean halt=false;for(int i=0;i<items.size();i++){
   Outcome result;if(halt||stopped.getAsBoolean())result=new Outcome(describe.apply(items.get(i)),State.NOT_SENT,"未开始");
   else try{result=step.send(items.get(i),i+1,items.size());}catch(Failure e){result=e.outcome;halt=true;}
   if(result.state!=State.CONFIRMED)halt=true;results.add(result);done.accept(result);
  }return results;
 }
 static String summary(List<Outcome> results,boolean cloud){int ok=0,failed=0,uncertain=0,skipped=0;for(Outcome r:results)switch(r.state){case CONFIRMED:ok++;break;case FAILED:failed++;break;case UNCONFIRMED:uncertain++;break;default:skipped++;}
  return (cloud?"已上传加密包 ":"已确认接收 ")+ok+"/"+results.size()+" · 失败 "+failed+" · 未确认 "+uncertain+" · 未发送 "+skipped;
 }
}
