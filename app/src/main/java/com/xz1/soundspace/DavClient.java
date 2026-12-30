package com.xz1.soundspace;

import android.util.Xml;
import org.xmlpull.v1.XmlPullParser;
import okhttp3.*;
import okio.BufferedSink;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.TimeUnit;

final class DavClient {
    final HttpUrl ROOT;
    static final long LIMIT = 512L*1024L*1024L;
    static final MediaType XML = MediaType.get("application/xml; charset=utf-8");
    static final MediaType OCTETS = MediaType.get("application/octet-stream");
    private final OkHttpClient http = new OkHttpClient.Builder()
        .connectTimeout(20,TimeUnit.SECONDS).readTimeout(60,TimeUnit.SECONDS)
        .writeTimeout(120,TimeUnit.SECONDS).followRedirects(false).followSslRedirects(false).build();
    private final String auth;
    DavClient(String url,String user,String password) {
        HttpUrl root=HttpUrl.parse(url.trim());
        if(root==null||!root.isHttps()||!root.username().isEmpty()||!root.password().isEmpty()||root.query()!=null||root.fragment()!=null)throw new IllegalArgumentException("请输入 HTTPS 曲库完整地址");
        if(!root.encodedPath().endsWith("/"))root=root.newBuilder().addPathSegment("").build();
        if(parts(root).size()==0)throw new IllegalArgumentException("请指定专用音乐目录");
        ROOT=root;if(!inside(root))throw new IllegalArgumentException("目录路径无效");
        auth=Credentials.basic(user,password,StandardCharsets.UTF_8);
    }
    void connect(boolean create)throws Exception {
        try{list(ROOT);}catch(HttpStatusException e){if(e.status!=404||!create)throw e;
            try(Response r=http.newCall(request(ROOT).method("MKCOL",null).build()).execute()){if(!r.isSuccessful()&&r.code()!=405)ok(r);}
            list(ROOT);
        }
    }
    static class Item {
        final HttpUrl url; final boolean folder; final String name; final String etag; final long size;
        Item(HttpUrl u,boolean d,String n,String t){this(u,d,n,t,-1);} Item(HttpUrl u,boolean d,String n,String t,long z){url=u;folder=d;name=n;etag=t;size=z;}
        boolean audio(){return !folder&&MusicMeta.audio(name);}
    }
    private static List<String> parts(HttpUrl u){
        List<String> x=new ArrayList<>(u.pathSegments());while(!x.isEmpty()&&x.get(x.size()-1).isEmpty())x.remove(x.size()-1);return x;
    }
    boolean inside(HttpUrl u) {
        if(u==null||!u.scheme().equals("https")||!u.host().equals(ROOT.host())||u.port()!=ROOT.port()
          ||!u.username().isEmpty()||!u.password().isEmpty()||u.query()!=null||u.fragment()!=null)return false;
        List<String> rp=parts(ROOT),p=parts(u);
        if(p.size()<rp.size()||!p.subList(0,rp.size()).equals(rp))return false;
        for(String s:p)if(s.isEmpty()||s.equals("..")||s.equals(".")||s.contains("/")||s.contains("\\"))return false;
        return true;
    }
    boolean samePath(HttpUrl a,HttpUrl b){return inside(a)&&inside(b)&&parts(a).equals(parts(b));}
    HttpUrl parent(HttpUrl current){
        if(!inside(current)||samePath(current,ROOT))return ROOT;
        List<String> p=parts(current);HttpUrl.Builder b=ROOT.newBuilder();
        for(int i=parts(ROOT).size();i<p.size()-1;i++)b.addPathSegment(p.get(i));
        if(!b.build().encodedPath().endsWith("/"))b.addPathSegment("");
        return b.build();
    }
    HttpUrl child(HttpUrl current,String name,boolean folder){
        if(!inside(current)||name==null||name.matches("(?s).*\\p{Cntrl}.*")||name.trim().isEmpty()||name.equals(".")||name.equals("..")||name.contains("/")||name.contains("\\"))throw new IllegalArgumentException("名称无效");
        HttpUrl.Builder b=current.newBuilder().addPathSegment(name);if(folder)b.addPathSegment("");return b.build();
    }
    private Request.Builder request(HttpUrl url){
        if(!inside(url))throw new IllegalArgumentException("路径不在音乐库内");
        return new Request.Builder().url(url).header("Authorization",auth);
    }
    private static void ok(Response r) throws IOException{
        if(!r.isSuccessful())throw new HttpStatusException(r.code());
    }
    List<Item> list(HttpUrl folder)throws Exception{return list(folder,false,null);}
    List<Item> list(HttpUrl folder,boolean extras,BatchEngine.Control control)throws Exception{
        String xml="<?xml version=\"1.0\" encoding=\"utf-8\"?><d:propfind xmlns:d=\"DAV:\"><d:prop><d:resourcetype/><d:getetag/><d:getcontentlength/></d:prop></d:propfind>";
        Request req=request(folder).header("Depth","1").method("PROPFIND",RequestBody.create(xml,XML)).build();
        Call call=http.newCall(req);Runnable cancel=call::cancel;if(control!=null){control.check();control.attach(cancel);}
        try(Response r=call.execute()){
            ok(r);if(r.body()==null)throw new IOException("空响应");
            XmlPullParser p=Xml.newPullParser();
            p.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES,true);
            p.setFeature(XmlPullParser.FEATURE_PROCESS_DOCDECL,false);
            p.setInput(r.body().byteStream(),null);
            List<Item> items=new ArrayList<>();String href=null,etag=null;long size=-1;boolean collection=false,inResponse=false,resourceType=false;
            for(int e=p.getEventType();e!=XmlPullParser.END_DOCUMENT;e=p.next()){
                if(control!=null)control.check();
                if(e==XmlPullParser.START_TAG && "DAV:".equals(p.getNamespace())){
                    switch(p.getName()){
                        case "response":inResponse=true;href=null;etag=null;size=-1;collection=false;resourceType=false;break;
                        case "href":if(inResponse&&href==null)href=p.nextText();break;
                        case "resourcetype":if(inResponse)resourceType=true;break;
                        case "collection":if(inResponse)collection=true;break;
                        case "getetag":if(inResponse)etag=p.nextText();break;
                        case "getcontentlength":if(inResponse){String value=p.nextText().trim();try{long n=Long.parseLong(value);if(n>=0)size=n;}catch(NumberFormatException ignored){}}break;
                    }
                }else if(e==XmlPullParser.END_TAG&&"DAV:".equals(p.getNamespace())&&"response".equals(p.getName())){
                    inResponse=false;if(href==null)continue;HttpUrl u=folder.resolve(href.trim());
                    if(!inside(u)||samePath(u,folder))continue;
                    List<String> fp=parts(folder),up=parts(u);
                    if(up.size()!=fp.size()+1||!up.subList(0,fp.size()).equals(fp))continue;
                    collection=collection||u.encodedPath().endsWith("/");
                    if(!collection&&!resourceType)continue;
                    if(collection&&!u.encodedPath().endsWith("/"))u=u.newBuilder().addPathSegment("").build();
                    String n=up.get(up.size()-1);Item item=new Item(u,collection,n,etag,size);
                    if(item.folder||item.audio()||Song.lyric(item.name)||Song.image(item.name)||extras&&BatchPlan.extra(item.name))items.add(item);
                    if(items.size()>60000)throw new IOException("目录文件过多，请使用较小的音乐目录");
                }
            }
            items.sort(Comparator.comparing((Item i)->!i.folder).thenComparing(i->i.name,String.CASE_INSENSITIVE_ORDER));return items;
        }finally{if(control!=null)control.clear(cancel);}
    }
    List<String> relative(HttpUrl u)throws IOException{
        if(!inside(u)||samePath(u,ROOT))throw new IOException("非法曲库路径");
        List<String> p=parts(u),root=parts(ROOT),relative=new ArrayList<>(p.subList(root.size(),p.size()));
        if(!BatchPlan.validPath(relative))throw new IOException("云端文件名或目录无法安全保存");return relative;
    }
    interface ScanProgress{void update(int dirs,int songs,int files);}
    BatchPlan scanAll(BatchEngine.Control ctl,ScanProgress progress)throws Exception{
        ArrayList<BatchPlan.Entry> found=new ArrayList<>();ArrayDeque<HttpUrl> dirs=new ArrayDeque<>();Set<String> visited=new HashSet<>();dirs.add(ROOT);int songs=0;
        while(!dirs.isEmpty()){
            ctl.check();HttpUrl folder=dirs.remove();if(!visited.add(folder.toString()))continue;
            if(visited.size()>1500)throw new IOException("曲库目录超过1500个，请指定较小的音乐根目录");
            for(Item i:list(folder,true,ctl)){
                ctl.check();
                if(i.folder){if(relative(i.url).size()>=48)throw new IOException("曲库目录嵌套过深");dirs.add(i.url);}
                else{found.add(new BatchPlan.Entry(i.url.toString(),i.etag,relative(i.url),i.size));if(i.audio())songs++;}
                if(found.size()>60000||dirs.size()>10000)throw new IOException("曲库文件过多，请指定较小的音乐根目录");
            }
            progress.update(visited.size(),songs,found.size());
        }
        ctl.check();return BatchPlan.build(found);
    }
    long downloadBatch(BatchPlan.Entry entry,OutputStream out,BatchEngine.Control ctl,BatchEngine.Bytes progress)throws Exception{
        HttpUrl u=HttpUrl.parse(entry.url);if(u==null||!inside(u)||!relative(u).equals(entry.parts)||!(entry.audio||BatchPlan.extra(entry.name)))throw new IOException("非法下载路径");
        Request.Builder request=request(u).header("Accept-Encoding","identity").get();if(entry.etag!=null&&!entry.etag.trim().isEmpty()&&!entry.etag.startsWith("W/"))request.header("If-Match",entry.etag.trim());
        Call call=http.newCall(request.build());Runnable cancel=call::cancel;ctl.check();ctl.attach(cancel);
        try(Response r=call.execute()){
            ok(r);if(r.code()!=200||r.body()==null)throw new IOException("无完整下载内容");String tag=r.header("ETag","");if(entry.etag!=null&&!entry.etag.isEmpty()&&!tag.isEmpty()&&!entry.etag.equals(tag))throw new IOException("云端文件已变化，请重新扫描");
            long announced=r.body().contentLength();if(announced<0&&entry.size<0)throw new IOException("无法核对文件长度");if(announced>LIMIT||entry.size>LIMIT)throw new IOException("单个文件超过512 MiB");if(announced>=0&&entry.size>=0&&announced!=entry.size)throw new IOException("云端文件长度已变化，请重新扫描");
            long total=0;try(InputStream in=r.body().byteStream()){byte[] buf=new byte[65536];int n;while((n=in.read(buf))!=-1){ctl.check();total+=n;if(total>LIMIT||entry.size>=0&&total>entry.size||announced>=0&&total>announced)throw new IOException("文件大小超出预期");out.write(buf,0,n);progress.update(total);}}
            ctl.check();if(announced>=0&&total!=announced||entry.size>=0&&total!=entry.size||entry.audio&&total<=0)throw new IOException("下载长度不完整");return total;
        }finally{ctl.clear(cancel);}
    }    void delete(Item i)throws Exception{
        if(!inside(i.url)||!i.audio()||i.url.encodedPath().endsWith("/")||samePath(i.url,ROOT))throw new IOException("只能删除曲库中的单个音频文件");
        Request.Builder b=request(i.url).delete();if(i.etag!=null&&!i.etag.trim().isEmpty())b.header("If-Match",i.etag.trim());
        try(Response r=http.newCall(b.build()).execute()){ok(r);}
    }
    void download(Item i,OutputStream output)throws Exception{
        if(!i.audio()||!inside(i.url))throw new IOException("非法歌曲路径");
        try(Response r=http.newCall(request(i.url).get().build()).execute()){
            ok(r);if(r.body()==null)throw new IOException("无下载内容");
            try(InputStream in=r.body().byteStream()){byte[] buf=new byte[32768];int n;while((n=in.read(buf))!=-1)output.write(buf,0,n);}
        }
    }
    static final class HttpStatusException extends IOException{final int status;HttpStatusException(int status){super("WebDAV 请求失败 HTTP "+status);this.status=status;}}
    private static boolean equalSegment(String a,String b){return java.text.Normalizer.normalize(a,java.text.Normalizer.Form.NFC).equalsIgnoreCase(java.text.Normalizer.normalize(b,java.text.Normalizer.Form.NFC));}
    private Item existingFolder(List<Item> rows,String name)throws IOException{
        for(Item i:rows)if(equalSegment(i.name,name)){if(!i.folder)throw new IOException("同名文件占用了目录名称："+name);return i;}return null;
    }
    /** Only create exact validated path components under Books, then confirm by listing. */
    HttpUrl ensureFolder(HttpUrl parent,String name)throws Exception{
        if(!MusicMeta.validSegment(name)||!inside(parent))throw new IOException("分类目录名称无效");
        Item existing=existingFolder(list(parent),name);if(existing!=null)return existing.url;
        try{mkdir(parent,name);}catch(HttpStatusException e){
            if(e.status!=405&&e.status!=409)throw e;
            existing=existingFolder(list(parent),name);if(existing==null)throw new IOException("无法确认云端目录已存在（HTTP "+e.status+"）");return existing.url;
        }
        existing=existingFolder(list(parent),name);if(existing==null)throw new IOException("目录已请求创建，但尚未确认存在，请稍后重试");return existing.url;
    }
    HttpUrl classificationFolder(String artist,String album)throws Exception{
        if(!MusicMeta.validSegment(artist)||!MusicMeta.validSegment(album))throw new IOException("歌手或专辑目录名称无效");
        HttpUrl artistFolder=ensureFolder(ROOT,artist);return ensureFolder(artistFolder,album);
    }    void mkdir(HttpUrl folder,String name)throws Exception{
        HttpUrl u=child(folder,name,true);
        try(Response r=http.newCall(request(u).method("MKCOL",null).build()).execute()){ok(r);}
    }
    void upload(HttpUrl folder,String name,File local)throws Exception{
        if(local.length()<=0||local.length()>LIMIT)throw new IOException("超过512 MiB 或文件为空");
        HttpUrl u=child(folder,name,false);
        Item item=new Item(u,false,name,null);
        if(!item.audio())throw new IOException("不支持此音频格式");
        for(Item e:list(folder))if(samePath(e.url,u))throw new IOException("同名文件已存在，未覆盖。");
        Request rq=request(u).header("If-None-Match","*").put(RequestBody.create(local,OCTETS)).build();
        try(Response r=http.newCall(rq).execute()){ok(r);}
    }

    interface StreamSource{InputStream open()throws IOException;}
    /** Upload to an explicitly selected classified directory. Never overwrite even a concurrent same-name file. */
    boolean uploadStream(HttpUrl folder,String name,long size,StreamSource source,BatchEngine.Control ctl,BatchEngine.Bytes progress)throws Exception{
        if(!inside(folder)||!BatchPlan.validSegment(name)||!(MusicMeta.audio(name)||BatchPlan.extra(name))||size>LIMIT||size==0)throw new IOException("文件或目录无效");
        HttpUrl u=child(folder,name,false);
        for(Item old:list(folder,true,ctl))if(equalSegment(old.name,name)){if(old.folder||!old.name.equals(name)||old.size>=0&&size>=0&&old.size!=size)throw new IOException("同名文件冲突，未覆盖");return false;}
        RequestBody body=new RequestBody(){public MediaType contentType(){return OCTETS;}public long contentLength(){return size;}
            public void writeTo(BufferedSink sink)throws IOException{ctl.check();long n=0;try(InputStream in=source.open()){if(in==null)throw new IOException("无法打开原文件");byte[] b=new byte[65536];int k;while((k=in.read(b))!=-1){ctl.check();n+=k;if(n>LIMIT||size>=0&&n>size)throw new IOException("原文件长度不符");sink.write(b,0,k);progress.update(n);}}if(n<=0||size>=0&&n!=size)throw new IOException("原文件长度不符");}};
        Call call=http.newCall(request(u).header("If-None-Match","*").put(body).build());Runnable cancel=call::cancel;ctl.check();ctl.attach(cancel);try(Response response=call.execute()){ok(response);}finally{ctl.clear(cancel);}return true;
    }
    static final class RangeUnsupported extends IOException{RangeUnsupported(){super("服务器不支持分段播放");}}
    static final class Range {byte[] data;long total;String etag;Range(byte[] d,long t,String e){data=d;total=t;etag=e;}}
    Range range(HttpUrl u,long start,long end,String tag)throws IOException {
        Request.Builder b=request(u).header("Range","bytes="+start+"-"+end).header("Accept-Encoding","identity");if(tag!=null&&!tag.startsWith("W/"))b.header("If-Match",tag);
        try(Response r=http.newCall(b.get().build()).execute()){
            if(r.code()==200)throw new RangeUnsupported();if(r.code()!=206)throw new HttpStatusException(r.code());
            String cr=r.header("Content-Range","");java.util.regex.Matcher m=java.util.regex.Pattern.compile("bytes (\\d+)-(\\d+)/(\\d+)").matcher(cr);
            if(!m.matches()||r.body()==null)throw new IOException("无效分段响应");long a=Long.parseLong(m.group(1)),z=Long.parseLong(m.group(2)),total=Long.parseLong(m.group(3));
            if(a!=start||z!=Math.min(end,total-1)||z<a||z-a+1>RangeSource.BLOCK||total<=0)throw new IOException("分段长度不符");
            byte[] data=LibraryStore.limited(r.body().byteStream(),RangeSource.BLOCK);if(data.length!=z-a+1)throw new EOFException();String e=r.header("ETag");if(tag!=null&&e!=null&&!tag.equals(e))throw new IOException("云端文件已改变");return new Range(data,total,e);
        }
    }
    byte[] small(HttpUrl u,int max)throws IOException{try(Response r=http.newCall(request(u).get().build()).execute()){ok(r);if(r.body()==null)throw new IOException("空文件");return LibraryStore.limited(r.body().byteStream(),max);}}
    ListenCache.Result downloadVerified(HttpUrl u,OutputStream out,String expectedTag,long expectedSize)throws IOException{
        Request.Builder b=request(u).header("Accept-Encoding","identity");if(ListenCache.strong(expectedTag))b.header("If-Match",expectedTag);
        try(Response r=http.newCall(b.get().build()).execute()){
            ok(r);if(r.code()!=200||r.body()==null)throw new IOException("音频响应不完整");String etag=r.header("ETag","");if(expectedTag!=null&&!expectedTag.isEmpty()&&!etag.isEmpty()&&!etag.equals(expectedTag))throw new IOException("云端文件已改变");
            long len=r.body().contentLength(),n=0,target=expectedSize>0?expectedSize:len;if(target<=0||target>LIMIT||len>=0&&len!=target)throw new IOException("无法验证原始文件长度");
            try(InputStream in=r.body().byteStream()){byte[] buf=new byte[65536];int count;while((count=in.read(buf))!=-1){n+=count;if(n>target)throw new IOException("音频长度不符");out.write(buf,0,count);}}
            if(n!=target)throw new EOFException("音频下载未完成");return new ListenCache.Result(n,etag.isEmpty()?expectedTag:etag);
        }
    }
    void downloadAudio(HttpUrl u,OutputStream out)throws IOException{try(Response r=http.newCall(request(u).get().build()).execute()){ok(r);if(r.body()==null)throw new IOException("空文件");long length=r.body().contentLength(),total=0;if(length>LIMIT)throw new IOException("超过512MiB");try(InputStream in=r.body().byteStream()){byte[] b=new byte[65536];int n;while((n=in.read(b))!=-1){total+=n;if(total>LIMIT)throw new IOException("超过512MiB");out.write(b,0,n);}}if(length>=0&&length!=total)throw new EOFException();}}
}
