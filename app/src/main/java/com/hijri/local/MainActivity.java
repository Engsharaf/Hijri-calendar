package com.hijri.local;
import android.Manifest;import android.app.*;import android.os.*;import android.content.*;import android.content.pm.PackageManager;import android.location.*;import android.graphics.Color;import android.graphics.Typeface;import android.graphics.drawable.GradientDrawable;import android.view.*;import android.widget.*;import android.icu.util.Calendar;import android.icu.util.IslamicCalendar;import java.time.*;import java.time.format.*;import java.util.*;
public class MainActivity extends Activity {
 final AppUpdater updater=new AppUpdater(this);
 final int ink=Color.rgb(16,60,54), green=Color.rgb(20,125,112), muted=Color.rgb(83,108,100), paper=Color.rgb(244,248,244); LinearLayout root; LocalDate selected=LocalDate.now(), lastToday=LocalDate.now(); final Handler handler=new Handler(Looper.getMainLooper()); boolean locating=false; String message="";
 final Runnable tick=new Runnable(){public void run(){LocalDate now=LocalDate.now();if(!now.equals(lastToday)){if(selected.equals(lastToday))selected=now;lastToday=now;render();CalendarWidget.refresh(MainActivity.this);}handler.postDelayed(this,15000);}};
 @Override public void onCreate(Bundle b){super.onCreate(b);getWindow().setStatusBarColor(ink);getWindow().setNavigationBarColor(ink);if(Build.VERSION.SDK_INT>=35)getWindow().getDecorView().setOnApplyWindowInsetsListener((v,insets)->{android.graphics.Insets x=insets.getInsets(WindowInsets.Type.systemBars());v.setPadding(x.left,x.top,x.right,x.bottom);return insets;});render();}
 private static final String LOCATION_SETUP = "location_setup_completed";
 private static final String AUTO_LOCATION = "automatic_location";
 private AlertDialog firstLaunchDialog;

 @Override public void onResume() {
     super.onResume();
     handler.removeCallbacks(tick);
     tick.run();
     render();
     CalendarWidget.refresh(this);
     if (!Hijri.prefs(this).getBoolean(LOCATION_SETUP, false)) {
         if (!hasLocationPermission()) {
             showFirstLaunchLocationDialog();
             return;
         }
         completeLocationSetup(true);
     }
     if (hasLocationPermission() && Hijri.prefs(this).getBoolean(AUTO_LOCATION, true)) {
         locate();
     }
     updater.autoCheck();
 }

 private boolean hasLocationPermission() {
     return checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION)
             == PackageManager.PERMISSION_GRANTED;
 }

 private void completeLocationSetup(boolean automatic) {
     Hijri.prefs(this).edit().putBoolean(LOCATION_SETUP, true)
             .putBoolean(AUTO_LOCATION, automatic).apply();
 }

 private void requestLocation() {
     if (hasLocationPermission()) {
         completeLocationSetup(true);
         locate();
     } else {
         requestPermissions(new String[]{Manifest.permission.ACCESS_COARSE_LOCATION}, 1);
     }
 }

 private void showFirstLaunchLocationDialog() {
     if (firstLaunchDialog != null && firstLaunchDialog.isShowing()) return;
     firstLaunchDialog = new AlertDialog.Builder(this)
         .setTitle("Welcome to Hijri Calendar")
         .setMessage("Allow location access to calculate the Hijri date based on your country.\n\nOnly approximate location is required.")
         .setCancelable(false)
         .setPositiveButton("Detect my location", (d, w) -> {
             completeLocationSetup(true);
             requestLocation();
         })
         .setNeutralButton("Select country", (d, w) -> {
             completeLocationSetup(false);
             settings();
         })
         .setNegativeButton("Skip", (d, w) -> completeLocationSetup(false))
         .create();
     firstLaunchDialog.show();
 }

 @Override public void onPause(){handler.removeCallbacks(tick);super.onPause();}
 int dp(float n){return (int)(n*getResources().getDisplayMetrics().density+.5f);}
 TextView text(String s,int size,int color,boolean bold){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);if(bold)t.setTypeface(null,Typeface.BOLD);return t;}
 GradientDrawable bg(int color,int radius){GradientDrawable g=new GradientDrawable();g.setColor(color);g.setCornerRadius(dp(radius));return g;}
 LinearLayout col(){LinearLayout l=new LinearLayout(this);l.setOrientation(1);return l;}
 void gap(LinearLayout l,int h){l.addView(new View(this),new LinearLayout.LayoutParams(1,dp(h)));}
 Button button(String s,Runnable f){Button b=new Button(this);b.setText(s);b.setAllCaps(false);b.setTextColor(ink);b.setOnClickListener(v->f.run());return b;}
 void render(){ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.setBackgroundColor(paper);root=col();root.setPadding(dp(20),dp(24),dp(20),dp(24));scroll.addView(root);setContentView(scroll);root.addView(text("HIJRI  •  التقويم الهجري",14,green,true));gap(root,8);root.addView(text("Your lunar calendar",29,ink,true));gap(root,16);
 LocalDate today=LocalDate.now();boolean isSelectedToday=selected.equals(today);LinearLayout hero=col();hero.setPadding(dp(20),dp(20),dp(20),dp(20));hero.setBackground(bg(ink,22));hero.addView(text(isSelectedToday?"TODAY  /  اليوم":"SELECTED DAY  /  اليوم المختار",12,0xffb5ded1,true));hero.addView(text(Hijri.label(this,selected,false),29,Color.WHITE,true));hero.addView(text(Hijri.label(this,selected,true),24,0xffe9d7a2,true));hero.addView(text(selected.format(DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy")),15,Color.WHITE,false));gap(hero,8);hero.addView(text(ZoneId.systemDefault().getId()+"  •  "+Hijri.method(this),13,0xffb5ded1,false));root.addView(hero);gap(root,16);
 IslamicCalendar h=Hijri.calendar(this,selected);int day=h.get(Calendar.DAY_OF_MONTH), length=h.getActualMaximum(Calendar.DAY_OF_MONTH);LocalDate start=selected.minusDays(day-1);LinearLayout nav=new LinearLayout(this);nav.setGravity(Gravity.CENTER_VERTICAL);nav.addView(button("‹",()->{selected=start.minusDays(1);render();}));TextView title=text(Hijri.EN[h.get(Calendar.MONTH)]+" "+h.get(Calendar.YEAR),19,ink,true);title.setGravity(Gravity.CENTER);nav.addView(title,new LinearLayout.LayoutParams(0,-2,1));nav.addView(button("›",()->{selected=start.plusDays(length);render();}));root.addView(nav);
 String[] weekdays={"Sat","Sun","Mon","Tue","Wed","Thu","Fri"};LinearLayout names=new LinearLayout(this);for(String w:weekdays){TextView t=text(w,12,muted,true);t.setGravity(Gravity.CENTER);names.addView(t,new LinearLayout.LayoutParams(0,dp(30),1));}root.addView(names);int skip=(start.getDayOfWeek().getValue()+1)%7;for(int r=0;r<6;r++){if(r*7>=skip+length)break;LinearLayout line=new LinearLayout(this);for(int k=0;k<7;k++){int n=r*7+k-skip+1;LinearLayout cell=col();cell.setGravity(Gravity.CENTER);LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,dp(58),1);lp.setMargins(dp(2),dp(2),dp(2),dp(2));line.addView(cell,lp);if(n<1||n>length)continue;LocalDate d=start.plusDays(n-1);boolean isToday=d.equals(today), isSelected=d.equals(selected);cell.setBackground(bg(isToday?green:isSelected?0xffd5e8df:Color.WHITE,10));cell.addView(text(""+n,18,isToday?Color.WHITE:ink,true));cell.addView(text(d.getDayOfMonth()+" "+d.format(DateTimeFormatter.ofPattern("MMM")),10,isToday?Color.WHITE:muted,false));cell.setOnClickListener(v->{selected=d;render();});}root.addView(line);}
 gap(root,8);root.addView(text("Selected: "+Hijri.label(this,selected,false)+"  •  "+selected,14,ink,false));root.addView(button("Back to today",()->{selected=LocalDate.now();render();}));gap(root,10);root.addView(text("LOCATION & CALCULATION",13,green,true));String country=Hijri.country(this);String place=Hijri.prefs(this).getString("place",country.isEmpty()?"Not detected":new Locale("",country).getDisplayCountry());root.addView(text(place+"  •  "+Hijri.method(this),16,ink,true));root.addView(button(locating?"Detecting location…":"Detect my location",this::requestLocation));if(!message.isEmpty())root.addView(text(message,13,muted,false));root.addView(button("Change country / calculation",this::settings));int off=Hijri.prefs(this).getInt("offset",0);root.addView(text("Moon-sighting correction: "+(off>0?"+":"")+off+" day(s)",15,ink,true));LinearLayout adjust=new LinearLayout(this);for(int delta:new int[]{-1,0,1}){Button b=button(delta==0?"Reset":delta<0?"−1 day":"+1 day",()->{Hijri.prefs(this).edit().putInt("offset",delta==0?0:Math.max(-2,Math.min(2,Hijri.prefs(this).getInt("offset",0)+delta))).apply();render();CalendarWidget.refresh(this);});adjust.addView(b,new LinearLayout.LayoutParams(0,-2,1));}root.addView(adjust);gap(root,16);root.addView(text("APP UPDATES",13,green,true));root.addView(button("Check for updates",()->updater.check(true)));root.addView(button("Install downloaded update",updater::installPending));gap(root,10);root.addView(text("Calculated dates are estimates, not official local moon-sighting announcements. Dates change at local midnight. Location is used only to select a country profile; no background tracking.",13,muted,false));}
 void settings(){LinearLayout panel=col();panel.setPadding(dp(20),dp(8),dp(20),dp(8));EditText country=new EditText(this);country.setHint("Country code (EG, US, SA)");country.setText(Hijri.country(this));panel.addView(country);Spinner spinner=new Spinner(this);String[] methods={"Auto","Umm al-Qura","Astronomical","Civil"};spinner.setAdapter(new ArrayAdapter<>(this,android.R.layout.simple_spinner_dropdown_item,methods));spinner.setSelection(Arrays.asList(methods).indexOf(Hijri.prefs(this).getString("method","Auto")));panel.addView(spinner);new AlertDialog.Builder(this).setTitle("Calendar settings").setView(panel).setNegativeButton("Cancel",null).setPositiveButton("Save",(d,w)->{String cc=country.getText().toString().trim().toUpperCase(Locale.ROOT);if(!Arrays.asList(Locale.getISOCountries()).contains(cc)){Toast.makeText(this,"Enter a valid two-letter country code",Toast.LENGTH_LONG).show();return;}Hijri.prefs(this).edit().putString("country",cc).putString("place",new Locale("",cc).getDisplayCountry()).putString("method",spinner.getSelectedItem().toString()).putBoolean(AUTO_LOCATION,false).apply();render();CalendarWidget.refresh(this);}).show();}
 @Override public void onRequestPermissionsResult(int r, String[] p, int[] g) {
     super.onRequestPermissionsResult(r, p, g);
     if (r != 1) return;
     boolean granted = g.length > 0 && g[0] == PackageManager.PERMISSION_GRANTED;
     completeLocationSetup(granted);
     if (granted) {
         locate();
     } else {
         message = "Location denied. Set country manually.";
         render();
     }
 }

 void locate(){if(locating||checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION)!=PackageManager.PERMISSION_GRANTED)return;locating=true;message="";render();LocationManager lm=(LocationManager)getSystemService(LOCATION_SERVICE);try{String provider=lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER)?LocationManager.NETWORK_PROVIDER:LocationManager.GPS_PROVIDER;Location cached=lm.getLastKnownLocation(provider);if(cached!=null&&System.currentTimeMillis()-cached.getTime()<3600000){resolve(cached);return;}if(Build.VERSION.SDK_INT>=30){android.os.CancellationSignal signal=new android.os.CancellationSignal();handler.postDelayed(()->{if(locating){signal.cancel();finishLocation("Location unavailable. Set country manually.");}},15000);lm.getCurrentLocation(provider,signal,getMainExecutor(),l->{if(l!=null)resolve(l);else finishLocation("Location unavailable. Set country manually.");});}else{lm.requestSingleUpdate(provider,new LocationListener(){public void onLocationChanged(Location l){resolve(l);}public void onProviderEnabled(String p){}public void onProviderDisabled(String p){finishLocation("Location disabled.");}public void onStatusChanged(String p,int s,Bundle b){}},Looper.getMainLooper());handler.postDelayed(()->{if(locating)finishLocation("Location unavailable. Set country manually.");},15000);}}catch(Exception e){finishLocation("Location unavailable. Set country manually.");}}
 void resolve(Location l){new Thread(()->{try{List<Address> addresses=new Geocoder(this,Locale.ENGLISH).getFromLocation(l.getLatitude(),l.getLongitude(),1);if(addresses==null||addresses.isEmpty())throw new Exception();Address a=addresses.get(0);String cc=a.getCountryCode();if(cc==null)throw new Exception();String place=(a.getLocality()==null?"":a.getLocality()+", ")+a.getCountryName();runOnUiThread(()->{if(!Hijri.prefs(this).getBoolean(AUTO_LOCATION,true)){finishLocation("");return;}Hijri.prefs(this).edit().putString("country",cc).putString("place",place).apply();finishLocation("Location updated.");CalendarWidget.refresh(this);});}catch(Exception e){runOnUiThread(()->finishLocation("Country lookup unavailable. Set country manually."));}}).start();}
 void finishLocation(String s){locating=false;message=s;if(!isFinishing()&&!isDestroyed())render();}
}