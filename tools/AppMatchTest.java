import com.hamza.lumo.home.AppMatch;
public class AppMatchTest {
  static int fail=0;
  static void eq(String t,String q,int want){ int got=AppMatch.score(t,q,false); if(got!=want){fail++; System.out.println("FAIL "+t+" / "+q+" got "+got+" want "+want);} }
  public static void main(String[] a){
    eq("WhatsApp","what",0); eq("YouTube","yt",2); eq("Google Maps","gm",2); eq("YouTube","tube",3);
    eq("WhatsApp","watsapp",4); eq("Chrome","chorme",4); eq("Camera","cmaera",4); eq("Chrome","xyz",AppMatch.NONE);
    eq("Clock","a",AppMatch.NONE); eq("Files","fire",4); eq("Phone","zzzz",AppMatch.NONE);
    System.out.println(fail==0?"all 11 checks passed":fail+" failed");
    if(fail>0) System.exit(1);
  }
}
