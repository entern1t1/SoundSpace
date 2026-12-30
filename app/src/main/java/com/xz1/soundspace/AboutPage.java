package com.xz1.soundspace;
import android.app.Dialog;
import android.content.Intent;
import android.net.Uri;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.view.*;
import android.widget.*;
/** Dedicated About page uses the installed package version, public author identity and verified links. */
final class AboutPage {
 static final String AUTHOR="https://github.com/entern1t1",PROJECT=AUTHOR+"/SoundSpace",RELEASES=PROJECT+"/releases",LICENSE="https://polyformproject.org/licenses/noncommercial/1.0.0/";
 static String version(MainActivity a){try{return a.getPackageManager().getPackageInfo(a.getPackageName(),0).versionName;}catch(Exception e){return "未知";}}
 static void open(MainActivity a,String url){try{a.startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(url)));}catch(Exception e){a.message("无法打开浏览器："+url);}}
 static void show(MainActivity a){
  Dialog dialog=new Dialog(a,android.R.style.Theme_Material_NoActionBar);LinearLayout root=a.vertical();root.setBackgroundColor(a.paper);root.setPadding(a.dp(18),a.dp(12),a.dp(18),a.dp(12));
  LinearLayout top=a.row();TextView back=a.action("‹",dialog::dismiss);back.setTextSize(30);back.setContentDescription("返回设置");top.addView(back,a.dp(48),a.dp(50));TextView heading=a.bold("关于曲间",21,a.ink);top.addView(heading,a.weight());root.addView(top,-1,a.dp(56));
  ScrollView scroll=new ScrollView(a);scroll.setFillViewport(true);scroll.setVerticalScrollBarEnabled(false);LinearLayout v=a.vertical();v.setPadding(0,a.dp(12),0,a.dp(24));scroll.addView(v);root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
  LinearLayout hero=a.card();hero.setGravity(Gravity.CENTER_HORIZONTAL);hero.setPadding(a.dp(20),a.dp(24),a.dp(20),a.dp(24));ImageView logo=new ImageView(a);logo.setImageDrawable(a.getApplicationInfo().loadIcon(a.getPackageManager()));logo.setScaleType(ImageView.ScaleType.FIT_CENTER);hero.addView(logo,a.dp(88),a.dp(88));TextView name=a.bold("曲间",28,a.ink);name.setGravity(Gravity.CENTER);name.setPadding(0,a.dp(12),0,0);hero.addView(name);TextView english=a.label("SOUNDSPACE",12,a.muted);english.setGravity(Gravity.CENTER);english.setLetterSpacing(.16f);hero.addView(english);TextView ver=a.bold("v"+version(a),14,a.accent);ver.setPadding(a.dp(15),a.dp(7),a.dp(15),a.dp(7));ver.setBackground(a.shape(a.surface,20));LinearLayout.LayoutParams vp=new LinearLayout.LayoutParams(-2,-2);vp.topMargin=a.dp(12);hero.addView(ver,vp);TextView desc=a.label("给喜欢的音乐，留一个安静的地方。",14,a.muted);desc.setGravity(Gravity.CENTER);desc.setPadding(0,a.dp(15),0,0);hero.addView(desc);v.addView(hero,a.cardParams());
  LinearLayout author=a.card();LinearLayout row=a.row();ImageView avatar=new ImageView(a);avatar.setImageResource(R.drawable.developer_avatar);avatar.setScaleType(ImageView.ScaleType.CENTER_CROP);avatar.setBackground(a.shape(a.surface,30));avatar.setClipToOutline(true);row.addView(avatar,a.dp(62),a.dp(62));LinearLayout identity=a.vertical();identity.setPadding(a.dp(14),0,0,0);identity.addView(a.label("开发者",12,a.muted));identity.addView(a.bold("entern1t1",20,a.ink));identity.addView(a.label("GitHub 个人主页",12,a.accent));row.addView(identity,a.weight());row.addView(a.label("›",24,a.muted));row.setClickable(true);row.setContentDescription("开发者 entern1t1 GitHub 个人主页");row.setOnClickListener(x->open(a,AUTHOR));author.addView(row,-1,-2);v.addView(author,a.cardParams());
  TextView section=a.bold("项目与更新",15,a.muted);section.setPadding(a.dp(8),a.dp(6),0,a.dp(8));v.addView(section);
  LinearLayout links=a.card();entry(a,links,"项目主页","GitHub · SoundSpace",PROJECT);divider(a,links);entry(a,links,"版本更新","查看 Releases 与更新记录",RELEASES);divider(a,links);entry(a,links,"项目许可证","PolyForm Noncommercial 1.0.0",LICENSE);v.addView(links,a.cardParams());
  TextView note=a.label("私有音乐收藏 · 原始音频直读，不转码。\n蓝牙 LDAC 由设备与耳机协商。",12,a.muted);note.setGravity(Gravity.CENTER);note.setPadding(a.dp(8),a.dp(8),a.dp(8),0);v.addView(note);dialog.setContentView(root);dialog.show();dialog.getWindow().setLayout(-1,-1);dialog.getWindow().setStatusBarColor(a.paper);dialog.getWindow().setNavigationBarColor(a.paper);if(!a.dark)dialog.getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR|View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
 }
 static void divider(MainActivity a,LinearLayout parent){View line=new View(a);line.setBackgroundColor(a.surface);LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,a.dp(1));lp.topMargin=a.dp(4);lp.bottomMargin=a.dp(4);parent.addView(line,lp);}
 static void entry(MainActivity a,LinearLayout parent,String title,String desc,String url){LinearLayout row=a.row();row.setMinimumHeight(a.dp(64));LinearLayout text=a.vertical();text.addView(a.bold(title,16,a.ink));text.addView(a.label(desc,12,a.muted));row.addView(text,a.weight());row.addView(a.label("↗",21,a.accent));row.setClickable(true);row.setContentDescription(title+"，"+desc);row.setOnClickListener(x->open(a,url));parent.addView(row,-1,-2);}
}
