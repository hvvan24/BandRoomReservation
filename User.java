public class User { //유저 한 명 정보

    private String studentId;//회원의 학번
    private String name;//회원의 이름
    private String salt;//salting 처리로 해시 보안성 강화.임의 난수 값
    private String passwordHash;//해시 처리한 비밀번호

    public User(String studentId, String name,
                String salt, String passwordHash) {

        this.studentId = studentId;
        this.name = name;
        this.salt = salt;
        this.passwordHash = passwordHash;
    }//생섣자

    public String getStudentId() {
        return studentId;
    }

    public String getName() {
        return name;
    }

    public String getSalt() {
        return salt;
    }

    public String getPasswordHash() {
        return passwordHash;
    }
    //각 값을 return하는 method
}