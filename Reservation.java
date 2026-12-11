import java.time.LocalDate;//날짜 관리

public class Reservation { //예약 건당 정보

    private String userId;//예약 회원 아이디
    private String title;//예약자 이름
    private LocalDate date;//예약 날짜
    private int startTime;//시작 시간
    private int endTime;//종료 시간

    public Reservation(String userId, String title,
                       LocalDate date, int startTime, int endTime) {

        this.userId = userId;
        this.title = title;
        this.date = date;
        this.startTime = startTime;
        this.endTime = endTime;
    }//생성자

    public String getUserId() {
        return userId;
    }

    public String getTitle() {
        return title;
    }

    public LocalDate getDate() {
        return date;
    }

    public int getStartTime() {
        return startTime;
    }

    public int getEndTime() {
        return endTime;
    }

    public void setTitle(String title) {
        this.title = title;
    }
    //각각의 값을 return하는 method
}