package com.hijri.local;
import android.app.*;import android.appwidget.*;import android.content.*;import android.widget.RemoteViews;import java.time.*;import java.time.format.*;
public class CalendarWidget extends AppWidgetProvider {
 static void refresh(Context c){AppWidgetManager m=AppWidgetManager.getInstance(c);for(int id:m.getAppWidgetIds(new ComponentName(c,CalendarWidget.class))){RemoteViews v=new RemoteViews(c.getPackageName(),R.layout.widget);LocalDate d=LocalDate.now();v.setTextViewText(R.id.widget_hijri,Hijri.label(c,d,false));v.setTextViewText(R.id.widget_greg,d.format(DateTimeFormatter.ofPattern("EEE, d MMM yyyy")));v.setOnClickPendingIntent(R.id.widget_root,PendingIntent.getActivity(c,0,new Intent(c,MainActivity.class),PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT));m.updateAppWidget(id,v);}}
 @Override public void onUpdate(Context c,AppWidgetManager m,int[] ids){refresh(c);}
 @Override public void onReceive(Context c,Intent i){super.onReceive(c,i);refresh(c);}
}
