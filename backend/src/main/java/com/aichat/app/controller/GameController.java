package com.aichat.app.controller;

import com.aichat.app.dto.ApiResponse;
import com.aichat.app.dto.GameActionErrorResponse;
import com.aichat.app.dto.GameCreateRequest;
import com.aichat.app.dto.GameJoinRequest;
import com.aichat.app.dto.GameLeaveRequest;
import com.aichat.app.dto.GameMoveRequest;
import com.aichat.app.dto.GameRestartRequest;
import com.aichat.app.dto.GameStateResponse;
import com.aichat.app.service.GameService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.messaging.handler.annotation.MessageExceptionHandler;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.security.Principal;
import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@RestController
@RequestMapping("/api/game")
@RequiredArgsConstructor
public class GameController {

    private final GameService gameService;
    private final SimpMessagingTemplate messagingTemplate;

    @MessageMapping("/game.create")
    public void create(@Payload @Valid GameCreateRequest request, Principal principal) {
        GameStateResponse state = gameService.createGame(principal.getName(), request.getOpponentUserId());
        broadcastState(state);
    }

    @MessageMapping("/game.join")
    public void join(@Payload @Valid GameJoinRequest request, Principal principal) {
        GameStateResponse state = gameService.joinGame(principal.getName(), request.getGameId());
        broadcastState(state);
    }

    @MessageMapping("/game.move")
    public void move(@Payload @Valid GameMoveRequest request, Principal principal) {
        GameStateResponse state = gameService.makeMove(
                principal.getName(), request.getGameId(), request.getRow(), request.getCol());
        broadcastState(state);
    }

    @MessageMapping("/game.restart")
    public void restart(@Payload @Valid GameRestartRequest request, Principal principal) {
        GameStateResponse state = gameService.restart(principal.getName(), request.getGameId());
        broadcastState(state);
    }

    @MessageMapping("/game.leave")
    public void leave(@Payload @Valid GameLeaveRequest request, Principal principal) {
        GameStateResponse state = gameService.leave(principal.getName(), request.getGameId());
        broadcastState(state);
    }

    @GetMapping("/{gameId}")
    public ResponseEntity<ApiResponse<GameStateResponse>> getGame(
            @PathVariable String gameId,
            @AuthenticationPrincipal UserDetails userDetails) {
        GameStateResponse state = gameService.getGameForUser(gameId, userDetails.getUsername());
        return ResponseEntity.ok(ApiResponse.success("Game fetched", state));
    }

    @GetMapping("/my-active")
    public ResponseEntity<ApiResponse<List<GameStateResponse>>> myActive(
            @AuthenticationPrincipal UserDetails userDetails) {
        return ResponseEntity.ok(ApiResponse.success(
                "Active games fetched", gameService.getMyActiveGames(userDetails.getUsername())));
    }

    @MessageExceptionHandler({IllegalArgumentException.class, AccessDeniedException.class, RuntimeException.class})
    public void onWsError(Exception ex, Principal principal) {
        if (principal == null) return;
        GameActionErrorResponse err = GameActionErrorResponse.builder()
                .code(ex instanceof AccessDeniedException ? "FORBIDDEN" : "BAD_REQUEST")
                .action("game")
                .gameId(null)
                .message(ex.getMessage())
                .timestamp(LocalDateTime.now())
                .build();
        messagingTemplate.convertAndSendToUser(principal.getName(), "/queue/game-errors", err);
    }

    private void broadcastState(GameStateResponse state) {
        for (String email : gameService.getParticipantEmails(state.getGameId())) {
            messagingTemplate.convertAndSendToUser(email, "/queue/game", state);
        }
        // Optional public topic for observers/debug tools
        messagingTemplate.convertAndSend("/topic/game/" + state.getGameId(), state);
        log.debug("Game {} state broadcasted status={}", state.getGameId(), state.getStatus());
    }
}
