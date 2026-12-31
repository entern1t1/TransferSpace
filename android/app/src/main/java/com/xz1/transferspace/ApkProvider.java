package com.xz1.transferspace;
import android.content.*;import android.database.*;import android.net.Uri;import android.os.*;import android.provider.OpenableColumns;import java.io.*;
public final class ApkProvider extends ContentProvider {
 public boolean onCreate(){return true;}
 File data(Uri u)throws FileNotFoundException{String id=u.getLastPathSegment();if(!Envelope.id(id))throw new FileNotFoundException();File f=new File(new File(getContext().getFilesDir(),"inbox"),id+".data");if(!f.isFile())throw new FileNotFoundException();return f;}
 public ParcelFileDescriptor openFile(Uri u,String mode)throws FileNotFoundException{if(!mode.equals("r"))throw new FileNotFoundException();return ParcelFileDescriptor.open(data(u),ParcelFileDescriptor.MODE_READ_ONLY);}
 public String getType(Uri u){return "application/vnd.android.package-archive";}
 public Cursor query(Uri u,String[] projection,String selection,String[] args,String sort){try{File f=data(u);MatrixCursor c=new MatrixCursor(new String[]{OpenableColumns.DISPLAY_NAME,OpenableColumns.SIZE});c.addRow(new Object[]{"received.apk",f.length()});return c;}catch(Exception e){return null;}}
 public Uri insert(Uri a,ContentValues b){throw new UnsupportedOperationException();}public int update(Uri a,ContentValues b,String c,String[] d){throw new UnsupportedOperationException();}public int delete(Uri a,String b,String[] c){throw new UnsupportedOperationException();}
}
