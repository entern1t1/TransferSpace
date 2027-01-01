package com.xz1.transferspace;
import java.util.*;
import java.util.concurrent.atomic.AtomicBoolean;
public final class BatchSendTest{
 static int n;static void yes(boolean x){if(!x)throw new AssertionError("check "+(++n));n++;}
 static BatchSend.Outcome ok(String x){return new BatchSend.Outcome(x,BatchSend.State.CONFIRMED,"ok");}
 public static void main(String[] args){
  List<String> files=BatchSend.selection(Arrays.asList("same/A.txt","other/A.txt","same/A.txt","zero.bin"));
  yes(files.size()==3);yes(files.get(1).equals("other/A.txt"));
  List<String> calls=new ArrayList<>();
  List<BatchSend.Outcome> r=BatchSend.run(files,()->false,(x,i,total)->{yes(total==3&&i==calls.size()+1);calls.add(x);return ok(x);},x->x,o->{});
  yes(calls.equals(files));yes(r.size()==3);yes(BatchSend.summary(r,false).contains("已确认接收 3/3"));
  calls.clear();r=BatchSend.run(files,()->false,(x,i,total)->{calls.add(x);if(i==2)throw new BatchSend.Failure(x,true,"ack lost");return ok(x);},x->x,o->{});
  yes(calls.size()==2);yes(r.get(0).state==BatchSend.State.CONFIRMED);yes(r.get(1).state==BatchSend.State.UNCONFIRMED);yes(r.get(2).state==BatchSend.State.NOT_SENT);yes(r.get(2).name.equals("zero.bin"));
  calls.clear();r=BatchSend.run(files,()->false,(x,i,total)->{calls.add(x);throw new BatchSend.Failure(x,false,"open failed");},x->x,o->{});
  yes(calls.size()==1);yes(r.get(0).state==BatchSend.State.FAILED);yes(r.get(1).state==BatchSend.State.NOT_SENT);
  AtomicBoolean stop=new AtomicBoolean();calls.clear();r=BatchSend.run(files,stop::get,(x,i,total)->{calls.add(x);stop.set(true);return ok(x);},x->x,o->{});
  yes(calls.size()==1);yes(r.get(0).state==BatchSend.State.CONFIRMED);yes(r.get(1).state==BatchSend.State.NOT_SENT);yes(BatchSend.summary(r,true).contains("已上传加密包 1/3"));
  stop.set(true);r=BatchSend.run(files,stop::get,(x,i,total)->{throw new AssertionError("unexpected send");},x->x,o->{});yes(r.get(0).state==BatchSend.State.NOT_SENT);
  List<String> tooMany=new ArrayList<>();for(int i=0;i<33;i++)tooMany.add("x"+i);try{BatchSend.selection(tooMany);throw new AssertionError("limit");}catch(IllegalArgumentException expected){n++;}
  System.out.println(n+" Android batch state, selection, failure and stop checks passed");
 }
}
