import com.hamza.lumo.home.SmartSearch;
public class SmartSearchTest {
  static int fail=0;
  static void eq(String q, String want){ SmartSearch.Result r=SmartSearch.resolve(q); String got=r==null?"none":r.kind+":"+r.value; if(!got.equals(want)){fail++; System.out.println("FAIL '"+q+"' got "+got+" want "+want);} }
  public static void main(String[] a){
    eq("2+2","MATH:4"); eq("12*8","MATH:96"); eq("(3+4)*2","MATH:14"); eq("10/4","MATH:2.5"); eq("2^10","MATH:1024");
    eq("7 x 6","MATH:42"); eq("100-25-25","MATH:50"); eq("0.1+0.2","MATH:0.3"); eq("1,000+5","MATH:1005"); eq("1,5+1","none");
    eq("5 km to mi","CONVERT:3.10686 mi"); eq("100 c to f","CONVERT:212 f"); eq("32f in c","CONVERT:0 c");
    eq("2 gb to mb","CONVERT:2048 mb"); eq("5 km to kg","none"); eq("wifi","SETTING:android.settings.WIFI_SETTINGS"); eq("15% of 200","MATH:30"); eq("-5+8","MATH:3");
    eq("1/0","none"); eq("2+","none"); eq("((2","none"); eq("5","none"); eq("whatsapp","none"); eq("maps 2","none"); eq("","none");
    eq("google.com","LINK:https://google.com"); eq("https://github.com/introvert47/lumo","LINK:https://github.com/introvert47/lumo");
    eq("a@b.com","EMAIL:a@b.com"); eq("0300-1234567","PHONE:0300-1234567"); eq("+92 300 1234567","PHONE:+92 300 1234567");
    eq("timer 5 min","TIMER:300"); eq("Timer 90s","TIMER:90"); eq("timer 2 h","TIMER:7200"); eq("timer 0 m","none"); eq("timer 25 h","none"); eq("timer","none");
    System.out.println(fail==0?"all 36 checks passed":fail+" failed");
  }
}
