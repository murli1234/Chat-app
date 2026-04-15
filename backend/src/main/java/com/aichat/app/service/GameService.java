package com.aichat.app.service;

import com.aichat.app.dto.GameLastMove;
import com.aichat.app.dto.GameStateResponse;
import com.aichat.app.entity.User;
import com.aichat.app.exception.BadRequestException;
import com.aichat.app.exception.ResourceNotFoundException;
import com.aichat.app.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Service
@RequiredArgsConstructor
public class GameService {

    private final UserRepository userRepository;
    private final Map<String, GameSession> sessions = new ConcurrentHashMap<>();

    public GameStateResponse createGame(String creatorEmail, Long opponentUserId) {
        User creator = findUserByEmail(creatorEmail);
        User opponent = findUserById(opponentUserId);
        if (creator.getId().equals(opponent.getId())) {
            throw new BadRequestException("Cannot create game with yourself");
        }

        GameSession s = new GameSession();
        s.gameId = UUID.randomUUID().toString();
        s.playerXUserId = creator.getId();
        s.playerXEmail = creator.getEmail();
        s.playerOUserId = opponent.getId();
        s.playerOEmail = opponent.getEmail();
        s.currentTurn = "X";
        s.status = "WAITING";
        s.winner = null;
        s.board = new char[][]{{' ', ' ', ' '}, {' ', ' ', ' '}, {' ', ' ', ' '}};
        s.createdAt = LocalDateTime.now();
        s.updatedAt = s.createdAt;

        sessions.put(s.gameId, s);
        return toResponse(s);
    }

    public GameStateResponse joinGame(String playerEmail, String gameId) {
        GameSession s = getSession(gameId);
        synchronized (s) {
            assertParticipant(s, playerEmail);
            if (!"WAITING".equals(s.status)) {
                throw new BadRequestException("Game is not waiting for join");
            }
            if (playerEmail.equals(s.playerXEmail)) {
                throw new BadRequestException("Host cannot join own waiting slot");
            }
            s.status = "IN_PROGRESS";
            s.updatedAt = LocalDateTime.now();
            return toResponse(s);
        }
    }

    public GameStateResponse makeMove(String playerEmail, String gameId, int row, int col) {
        GameSession s = getSession(gameId);
        synchronized (s) {
            assertParticipant(s, playerEmail);
            if (!"IN_PROGRESS".equals(s.status)) {
                throw new BadRequestException("Game is not in progress");
            }
            if (row < 0 || row > 2 || col < 0 || col > 2) {
                throw new BadRequestException("Move out of board range");
            }

            String symbol = resolvePlayerSymbol(s, playerEmail);
            if (!s.currentTurn.equals(symbol)) {
                throw new BadRequestException("It is not your turn");
            }
            if (s.board[row][col] != ' ') {
                throw new BadRequestException("Cell is already occupied");
            }

            char mark = "X".equals(symbol) ? 'X' : 'O';
            s.board[row][col] = mark;
            s.lastMove = GameLastMove.builder()
                    .userId("X".equals(symbol) ? s.playerXUserId : s.playerOUserId)
                    .userEmail(playerEmail)
                    .symbol(symbol)
                    .row(row)
                    .col(col)
                    .build();

            if (hasWon(s.board, mark)) {
                s.status = "X".equals(symbol) ? "X_WON" : "O_WON";
                s.winner = symbol;
            } else if (isDraw(s.board)) {
                s.status = "DRAW";
                s.winner = null;
            } else {
                s.currentTurn = "X".equals(symbol) ? "O" : "X";
            }
            s.updatedAt = LocalDateTime.now();
            return toResponse(s);
        }
    }

    public GameStateResponse restart(String playerEmail, String gameId) {
        GameSession s = getSession(gameId);
        synchronized (s) {
            assertParticipant(s, playerEmail);
            s.board = new char[][]{{' ', ' ', ' '}, {' ', ' ', ' '}, {' ', ' ', ' '}};
            s.currentTurn = "X";
            s.status = "IN_PROGRESS";
            s.winner = null;
            s.lastMove = null;
            s.updatedAt = LocalDateTime.now();
            return toResponse(s);
        }
    }

    public GameStateResponse leave(String playerEmail, String gameId) {
        GameSession s = getSession(gameId);
        synchronized (s) {
            assertParticipant(s, playerEmail);
            if (!"CANCELLED".equals(s.status)) {
                s.status = "CANCELLED";
                s.updatedAt = LocalDateTime.now();
            }
            return toResponse(s);
        }
    }

    public GameStateResponse getGameForUser(String gameId, String userEmail) {
        GameSession s = getSession(gameId);
        assertParticipant(s, userEmail);
        return toResponse(s);
    }

    public List<GameStateResponse> getMyActiveGames(String userEmail) {
        List<GameStateResponse> list = new ArrayList<>();
        for (GameSession s : sessions.values()) {
            boolean participant = userEmail.equals(s.playerXEmail) || userEmail.equals(s.playerOEmail);
            boolean active = "WAITING".equals(s.status) || "IN_PROGRESS".equals(s.status);
            if (participant && active) {
                list.add(toResponse(s));
            }
        }
        return list;
    }

    public List<String> getParticipantEmails(String gameId) {
        GameSession s = getSession(gameId);
        List<String> emails = new ArrayList<>();
        if (s.playerXEmail != null) emails.add(s.playerXEmail);
        if (s.playerOEmail != null && !s.playerOEmail.equals(s.playerXEmail)) emails.add(s.playerOEmail);
        return emails;
    }

    private GameSession getSession(String gameId) {
        GameSession s = sessions.get(gameId);
        if (s == null) throw new ResourceNotFoundException("Game not found: " + gameId);
        return s;
    }

    private void assertParticipant(GameSession s, String email) {
        if (!email.equals(s.playerXEmail) && !email.equals(s.playerOEmail)) {
            throw new AccessDeniedException("You are not a participant of this game");
        }
    }

    private String resolvePlayerSymbol(GameSession s, String email) {
        if (email.equals(s.playerXEmail)) return "X";
        if (email.equals(s.playerOEmail)) return "O";
        throw new AccessDeniedException("You are not a participant of this game");
    }

    private User findUserByEmail(String email) {
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + email));
    }

    private User findUserById(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + id));
    }

    private boolean hasWon(char[][] b, char mark) {
        for (int i = 0; i < 3; i++) {
            if (b[i][0] == mark && b[i][1] == mark && b[i][2] == mark) return true;
            if (b[0][i] == mark && b[1][i] == mark && b[2][i] == mark) return true;
        }
        return (b[0][0] == mark && b[1][1] == mark && b[2][2] == mark)
                || (b[0][2] == mark && b[1][1] == mark && b[2][0] == mark);
    }

    private boolean isDraw(char[][] b) {
        for (int r = 0; r < 3; r++) {
            for (int c = 0; c < 3; c++) {
                if (b[r][c] == ' ') return false;
            }
        }
        return true;
    }

    private GameStateResponse toResponse(GameSession s) {
        List<List<String>> board = new ArrayList<>();
        for (int r = 0; r < 3; r++) {
            List<String> row = new ArrayList<>();
            for (int c = 0; c < 3; c++) {
                row.add(s.board[r][c] == ' ' ? "" : String.valueOf(s.board[r][c]));
            }
            board.add(row);
        }

        return GameStateResponse.builder()
                .gameId(s.gameId)
                .playerXUserId(s.playerXUserId)
                .playerXEmail(s.playerXEmail)
                .playerOUserId(s.playerOUserId)
                .playerOEmail(s.playerOEmail)
                .currentTurn(s.currentTurn)
                .status(s.status)
                .winner(s.winner)
                .lastMove(s.lastMove)
                .board(board)
                .createdAt(s.createdAt)
                .updatedAt(s.updatedAt)
                .build();
    }

    private static class GameSession {
        String gameId;
        Long playerXUserId;
        String playerXEmail;
        Long playerOUserId;
        String playerOEmail;
        String currentTurn;
        String status;
        String winner;
        char[][] board;
        GameLastMove lastMove;
        LocalDateTime createdAt;
        LocalDateTime updatedAt;
    }
}
