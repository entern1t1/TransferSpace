using System;using System.IO;using System.Drawing;using System.Linq;using System.Collections;using System.Collections.Generic;using System.Reflection;using System.Threading;using System.Windows.Forms;using TransferSpace;
internal static class BatchUiTest {
 const string Secret="AAECAwQFBgcICQoLDA0ODxAREhMUFRYXGBkaGxwdHh8";
 static object Field(object o,string n){return o.GetType().GetField(n,BindingFlags.Instance|BindingFlags.NonPublic).GetValue(o);}
 static void Call(object o,string n,params object[] a){o.GetType().GetMethod(n,BindingFlags.Instance|BindingFlags.NonPublic).Invoke(o,a);}
 static void Wait(Func<bool> done,int ms=120000){DateTime end=DateTime.UtcNow.AddMilliseconds(ms);while(!done()&&DateTime.UtcNow<end){Application.DoEvents();Thread.Sleep(10);}if(!done())throw new Exception("UI batch timeout");}
 static IEnumerable<Control> Controls(Control root){foreach(Control c in root.Controls){yield return c;foreach(Control d in Controls(c))yield return d;}}
 [STAThread]static void Main(string[] a){
  Application.EnableVisualStyles();Application.SetCompatibleTextRenderingDefault(false);string root=a[0];Directory.CreateDirectory(root);typeof(Storage).GetField("Home",BindingFlags.Public|BindingFlags.Static).SetValue(null,root);typeof(Storage).GetField("ProfileFile",BindingFlags.NonPublic|BindingFlags.Static).SetValue(null,Path.Combine(root,"profile.bin"));
  Profile p=new Profile{id=a[1],peerId=a[2],secret=Secret,name="Windows QA",peerAddress=a[3]};Storage.Save(p);int expected=int.Parse(a[4]);bool cancel=a[5]=="cancel";string[] files=BatchTransfer.Selection(a.Skip(6));if(files.Length!=a.Length-6)throw new Exception("unexpected duplicate IDs in test");
  if(BatchTransfer.Selection(new[]{files[0],files[0]}).Length!=1)throw new Exception("duplicate local path");try{BatchTransfer.Selection(Enumerable.Range(0,33).Select(x=>Path.Combine(root,"file"+x)));throw new Exception("missing max");}catch(InvalidDataException){}
  using(TransferWindow f=new TransferWindow()){f.StartPosition=FormStartPosition.Manual;f.Location=new Point(-12000,-12000);f.Show();Application.DoEvents();string captured=null;string[] rows=null;bool clicked=false;
   using(System.Windows.Forms.Timer timer=new System.Windows.Forms.Timer{Interval=20}){timer.Tick+=(s,e)=>{
    var d=Application.OpenForms.Cast<Form>().FirstOrDefault(x=>x.Text=="传输结果");if(d!=null){captured=Controls(d).OfType<Label>().First().Text;rows=Controls(d).OfType<ListBox>().First().Items.Cast<object>().Select(x=>x.ToString()).ToArray();d.Close();return;}
    if(cancel&&!clicked&&(bool)Field(f,"batchActive")){var stop=(Button)Field(f,"stopBatchButton");if(stop.Enabled){clicked=true;stop.PerformClick();}}
   };timer.Start();Call(f,"SendFiles",(object)files);Wait(()=>captured!=null&&!(bool)Field(f,"sending"));timer.Stop();}
   Console.WriteLine(captured);foreach(string row in rows)Console.WriteLine(row);
   IList sent=(IList)Field(f,"sent");if(sent.Count!=expected)throw new Exception("sent history count "+sent.Count);
   if(!captured.Contains("已确认 "+expected+"/"+files.Length))throw new Exception("wrong confirmed count");
   if(cancel&&(!clicked||!captured.Contains("未发送 "+(files.Length-expected))))throw new Exception("stop behavior failed");
   if(a[5]=="failure"&&(!captured.Contains("失败 1")||!captured.Contains("未发送 "+(files.Length-expected-1))))throw new Exception("failure stop behavior failed");
   foreach(TransferWindow.SentEntry entry in sent)Console.WriteLine("SENT "+entry.meta.id+" "+entry.meta.name+" "+entry.meta.size);
   f.Close();Console.WriteLine("PASS actual Windows batch UI action, summary and confirmed history");
  }
 }
}
