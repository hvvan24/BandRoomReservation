import java.util.ArrayList;
import java.util.Base64;
import java.security.SecureRandom;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

public class UserManager {

    private ArrayList<User> users = new ArrayList<>();
    //공통 구현 조건 3. collections 이용
    
    // 학번으로 회원 검색
    public User findUser(String studentId) {

        for (User u : users) {

            if (u.getStudentId().equals(studentId)) {
                return u;//검색 값과 기존 값 매칭 확인
            }
        }

        return null;
    }


    // 회원가입
    public boolean register(String studentId,
                            String name,
                            String password) {

        // 학번.학번은 8자리이다.matches()로 일치검사
        if (!studentId.matches("[0-9]{8}"))
            return false;

        // 이름과 비밀번호 검사
        if (name.isBlank() || password.length() < 8)
            return false;
        
        //비밀번호에 공백과 한글 제외
        if (!password.matches("[!-~]{8,}"))
            return false;
        
        // 이미 가입한 학번인지 검사
        if (findUser(studentId) != null)
            return false;

        // 비밀번호 해시 처리
        byte[] bytes = new byte[16];
        new SecureRandom().nextBytes(bytes);//난수 생성기로 16바이트 무작위 salt 생성

        String salt = Base64.getEncoder()
                .encodeToString(bytes);//문자열 변환

        String hash = hashPassword(password, salt);//해시값 생성

        // 회원 객체 생성 및 저장
        users.add(new User(studentId, name, salt, hash));

        return true;
    }


    // 로그인
    public User login(String studentId, String password) {

        User u = findUser(studentId);

        // 존재하지 않는 회원
        if (u == null)
            return null;

        // 저장된 비밀번호와 입력한 비밀번호 비교
        byte[] expected = Base64.getDecoder()
                .decode(u.getPasswordHash());//회원가입 당시 해시값

        byte[] actual = Base64.getDecoder()
                .decode(hashPassword(password, u.getSalt()));//입력한 비밀번호로 해시값 계산
        	
        if (MessageDigest.isEqual(expected, actual)) {
            return u;//비교 
        }

        return null;
    }


    // 비밀번호 해시 처리 메소드
    private String hashPassword(String password, String salt) {

        PBEKeySpec spec = new PBEKeySpec(
                password.toCharArray(),
                Base64.getDecoder().decode(salt),
                600000,
                256
        );

        try {

            SecretKeyFactory factory =
                    SecretKeyFactory.getInstance(
                            "PBKDF2WithHmacSHA256");

            byte[] hash = factory.generateSecret(spec)
                    .getEncoded();

            return Base64.getEncoder().encodeToString(hash);

        } catch (GeneralSecurityException e) {

            throw new IllegalStateException("비밀번호 처리 오류", e);

        } finally {

            spec.clearPassword();
        }
    }
    
 // 전체 회원 목록 반환. 새로운 ArrayList를 만들어 반환함으로써 외부 수정이 불가능하도록 보안 확보.
    public ArrayList<User> getAllUsers() {

        return new ArrayList<>(users);
    }


    // 파일에 저장되어 있던 회원 복원
    boolean restoreUser(User u) {

        if (u == null//없거나
                || !u.getStudentId().matches("[0-9]{8}")//학번이 8자리 아님
                || u.getName().isBlank())//이름이 비거나 공백으로만
            return false;

        if (findUser(u.getStudentId()) != null)
            return false;//중복검사

        if (Base64.getDecoder().decode(u.getSalt()).length != 16
                || Base64.getDecoder()
                         .decode(u.getPasswordHash()).length != 32)
            return false;
        //기존 byte는 [16]으로 설정하였다.
        users.add(u);

        return true;
    }
    
 // 파일 저장에 실패한 회원가입 취소
    public void rollbackRegistration(String studentId) {

        User u = findUser(studentId);

        if (u != null) {

            users.remove(u);
        }
    }
}