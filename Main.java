import javax.swing.*;
import java.io.IOException;

public class Main {

    public static void main(String[] args) {

        SwingUtilities.invokeLater(() -> {

            FileManager fm = new FileManager("data");

            try {

                UserManager um = fm.loadUsers();

                ReservationManager rm =
                        fm.loadReservations(um);

                new LoginFrame(um, rm, fm);

            } catch (IOException e) {

                JOptionPane.showMessageDialog(
                        null,
                        "데이터 불러오기 실패: "
                                + e.getMessage());
            }
        });
    }
}