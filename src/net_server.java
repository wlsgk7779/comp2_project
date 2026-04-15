import java.io.*;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class net_server {
    private static final int PORT = 4364;
    private static final int GRID_SIZE = 4;
    private ServerSocket serverSocket;
    private List<ClientHandler> clients = Collections.synchronizedList(new ArrayList<>());
    private int[][] gameBoard;
    private boolean[][] revealedCards;
    private Card firstCard = null;
    private int currentTurn = 0; // 현재 턴을 관리하는 인덱스
    private int score = 0;

    public static void main(String[] args) {
        new net_server().start_Server();
    }

    public void start_Server() {
        System.out.println("서버 시작 중");

        try {
            initGameBoard();

            serverSocket = new ServerSocket(PORT);
            System.out.println("서버가 포트 " + PORT + "에서 실행 중입니다.");

            while (true) {
                Socket socket = serverSocket.accept();
                System.out.println("클라이언트 연결됨: " + socket.getInetAddress());
                ClientHandler clientHandler = new ClientHandler(socket);
                clients.add(clientHandler);

                new Thread(clientHandler).start();



                broadcast("TURN:" + clients.get(currentTurn).name);

            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private void initGameBoard() {
        gameBoard = new int[GRID_SIZE][GRID_SIZE];
        List<Integer> board_num = new ArrayList<>();
        for(int i=1; i<=8;i++){
            board_num.add(i);
            board_num.add(i);
        }
        Collections.shuffle(board_num);
        int index = 0;
        for(int j=0; j<4; j++){
            for(int k=0; k<4; k++){
                gameBoard[j][k] = board_num.get(index);
                index++;
            }

        }
        revealedCards = new boolean[4][4];
    }

    private void broadcast(String message) {
        synchronized (clients) {
            for (ClientHandler client : clients) {
                client.sendMessage(message);
            }
        }
    }

    private synchronized void handleCardClick(ClientHandler client, int row, int col) {
        if (!clients.get(currentTurn).equals(client)) {
            System.out.println(clients.get(currentTurn));
            client.sendMessage("ERROR:현재 당신의 턴이 아닙니다.");
            return;
        }

        if (revealedCards[row][col]) {
            client.sendMessage("INVALID:이미 뒤집힌 카드입니다.");
            return;
        }

        revealedCards[row][col] = true;
        broadcast("CLICK:" + row + ":" + col);

        if (firstCard == null) {
            firstCard = new Card(row, col, gameBoard[row][col]);
        } else {
            Card secondCard = new Card(row, col, gameBoard[row][col]);
            boolean isMatched = firstCard.value == secondCard.value;

            if (isMatched) {
                broadcast("MATCH:" + firstCard.row + ":" + firstCard.col + ":" +
                        secondCard.row + ":" + secondCard.col + ":true");
                broadcast("SUCCESS:" +clients.get(currentTurn).name);
                client.increaseScore(15);

            } else {
                broadcast("MATCH:" + firstCard.row + ":" + firstCard.col + ":" +
                        secondCard.row + ":" + secondCard.col + ":false");

                revealedCards[firstCard.row][firstCard.col] = false;
                revealedCards[secondCard.row][secondCard.col] = false;
                nextTurn();
            }

            firstCard = null;

        }
    }

    private synchronized void nextTurn() {
        currentTurn = (currentTurn + 1) % clients.size();
        broadcast("TURN:" + clients.get(currentTurn).name);
    }

    private class ClientHandler implements Runnable {
        private Socket socket;
        private BufferedReader in;
        private PrintWriter out;
        private String name;

        public ClientHandler(Socket socket) {
            this.socket = socket;
            try {
                in = new BufferedReader(new InputStreamReader(socket.getInputStream(), "UTF-8"));
                out = new PrintWriter(new OutputStreamWriter(socket.getOutputStream(), "UTF-8"), true);
                sendMessage("NAME_REQUEST"); // 닉네임 요청
                this.name = in.readLine().trim(); // 클라이언트로부터 닉네임 수신
                System.out.println("클라이언트 연결됨: " + name);

            } catch (IOException e) {
                e.printStackTrace();
            }
        }
        public int getScore() {
            return score;
        }

        public void increaseScore(int amount) {
            score += amount;
            broadcast(name+":"+ score); // 점수 업데이트 메시지 전송 /////////////////////////////
        }

        @Override
        public void run() {
            try {
                sendMessage("NAME:" + name); // 클라이언트에게 닉네임 설정 완료 알림
                broadcast("NEW_CLIENT:" + name); // 다른 클라이언트에게 새로운 클라이언트 알림
                sendBoardInitialization();

                if (clients.size() == 1) {
                    // 첫 번째 클라이언트가 접속한 경우, 턴 알림
                    broadcast("TURN:" + name);
                }

                String message;
                while ((message = in.readLine()) != null) {
                    processMessage(this, message);
                }
            } catch (IOException e) {
                e.printStackTrace();
            } finally {
                try {
                    synchronized (clients) {
                        clients.remove(this); // 클라이언트 리스트에서 제거
                    }
                    broadcast("DISCONNECTED:" + name);
                    socket.close();
                } catch (IOException e) {
                    e.printStackTrace();
                }
            }
        }

        public void sendMessage(String message) {
            if (out != null) {
                out.println(message);
            } else {
                System.err.println("sendMessage 호출 시 out이 null입니다.");
            }
        }

        private void sendBoardInitialization() {
            StringBuilder initMessage = new StringBuilder("INIT_BOARD:");
            for (int row = 0; row < GRID_SIZE; row++) {
                for (int col = 0; col < GRID_SIZE; col++) {
                    initMessage.append(gameBoard[row][col]).append(":");
                }
            }
            sendMessage(initMessage.toString());
        }
    }




    private void processMessage(ClientHandler client, String message) {
        String[] parts = message.split(":");
        String command = parts[0];

        switch (command) {
            case "CLICK":
                int row = Integer.parseInt(parts[1]);
                int col = Integer.parseInt(parts[2]);
                handleCardClick(client, row, col);
                break;
            default:
                client.sendMessage("INVALID:알 수 없는 명령어입니다.");
        }
    }

    private static class Card {
        int row, col, value;

        public Card(int row, int col, int value) {
            this.row = row;
            this.col = col;
            this.value = value;
        }
    }
}
