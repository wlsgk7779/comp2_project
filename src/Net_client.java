import java.io.*;
import java.net.Socket;
import java.util.Timer;

public class Net_client {
    private Socket socket;
    private BufferedReader in;
    private PrintWriter out;
    private String clientName = ""; // 클라이언트 이름 저장
    private boolean isMyTurn = false; // 현재 턴 여부
    private final Card_Add gui;


    public Net_client(Card_Add gui) {
        this.gui = gui;
    }

    public void Connect_Server() {
        try {
            socket = new Socket("localhost", 4364);
            in = new BufferedReader(new InputStreamReader(socket.getInputStream(), "UTF-8"));
            out = new PrintWriter(new OutputStreamWriter(socket.getOutputStream(), "UTF-8"), true);

            new Thread(new Receiver()).start();

        } catch (IOException e) {
            e.printStackTrace();
        }
    }
    public void sendClientNicname(String clientName) {
        if(!clientName.isEmpty()){
            this.clientName = clientName;
            out.println(clientName);
        }
    }

    public void sendCardSelection(int row, int col) {
        if (isMyTurn) {
            out.println("CLICK:" + row + ":" + col);
        } else {
            gui.showMessage("현재 당신의 턴이 아닙니다!");
        }
    }

    class Receiver extends Thread {
        @Override
        public void run() {
            try {
                String message;
                while ((message = in.readLine()) != null) {
                    processMessage(message);
                }
            } catch (IOException e) {
                e.printStackTrace();
            }
        }

        private void processMessage(String message) {
            String[] parts = message.split(":");
            String command = parts[0];

            if(command.equals(clientName)){
                handleScoreUpdate(parts);
            }
            else{
                switch (command) {
                    case "NEW_CLIENT":
                        handleNewClient(parts);
                        break;

                    case "NAME_REQUEST": // 서버에서 클라이언트 이름 설정
                        handleNameRequest(parts);
                        break;

                    case "NAME": // 서버에서 클라이언트 이름 설정
                        handleClientName(parts);
                        break;

                    case "TURN": // 턴 변경
                        handleTurn(parts);
                        break;

                    case "CLICK": // 카드 뒤집기
                        handleCardFlip(parts);
                        break;

                    case "MATCH": // 매칭 결과
                        handleMatchResult(parts);
                        break;

                    case "INIT_BOARD": // 게임 보드 초기화
                        handleBoardInitialization(parts);
                        break;

                    case "DISCONNECTED": // 게임 보드 초기화
                        handleDisconnect(parts);
                        break;
                    case "SUCCESS": // 게임 보드 초기화
                        handleSuccess(parts);
                        break;

                    default:
                        System.err.println("알 수 없는 명령어: " + command);
                }
            }

        }
        private void handleNewClient(String[] parts) {
            String newClientName = parts[1];
            if (!newClientName.equals(clientName)) {
                gui.appendMessage(newClientName + "님이 게임에 참가하였습니다.");
            }
            System.out.println("새로운 클라이언트 접속: " + newClientName);
        }
        private void handleScoreUpdate(String[] parts) {
            int newScore = Integer.parseInt(parts[1]);
            gui.updateScore(newScore); // GUI에서 점수 업데이트
        }



        private void handleNameRequest(String[] parts) {
            sendClientNicname(clientName);
        }
        private void handleDisconnect(String[] parts) {
            gui.appendMessage(parts[1]+"님이 종료하였습니다.");
        }
        private void handleSuccess(String[] parts) {
            gui.appendMessage(parts[1]+"님이 카드를 맞추었습니다..");
        }

        private void handleClientName(String[] parts) {
            clientName = parts[1];
            System.out.println("서버로부터 클라이언트 이름 설정됨: " + clientName);
        }

        private void handleTurn(String[] parts) {
            String currentTurn = parts[1];
            isMyTurn = clientName.equals(currentTurn);

            if (isMyTurn) {
                gui.setTurn(true);
            } else {
                gui.setTurn(false);
                gui.appendMessage(parts[1]+"님의 턴입니다.");
            }
        }

        private void handleCardFlip(String[] parts) {
            int row = Integer.parseInt(parts[1]);
            int col = Integer.parseInt(parts[2]);
            gui.updateCard(row, col);
        }

        private void handleMatchResult(String[] parts) {
            int row1 = Integer.parseInt(parts[1]);
            int col1 = Integer.parseInt(parts[2]);
            int row2 = Integer.parseInt(parts[3]);
            int col2 = Integer.parseInt(parts[4]);
            boolean isMatched = Boolean.parseBoolean(parts[5]);


            gui.updateMatch(row1, col1, row2, col2, isMatched);
        }

        private void handleBoardInitialization(String[] parts) {
            int[][] gameBoard = new int[4][4];
            for (int i = 1; i < parts.length; i++) {
                int row = (i - 1) / 4;
                int col = (i - 1) % 4;
                gameBoard[row][col] = Integer.parseInt(parts[i]);
            }
            gui.initializeBoard(gameBoard);
        }
    }
}
