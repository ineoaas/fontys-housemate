package org.example.housematesolution.Presentation.controllers;

import jakarta.validation.Valid;
import org.example.housematesolution.Business.domain.Chore;
import org.example.housematesolution.Business.domain.ChoreCompletion;
import org.example.housematesolution.Business.domain.User;
import org.example.housematesolution.Business.services.ChoreService;
import org.example.housematesolution.Presentation.dtos.ChoreCompletionResponse;
import org.example.housematesolution.Presentation.dtos.ChoreResponse;
import org.example.housematesolution.Presentation.dtos.ChoreTurnResponse;
import org.example.housematesolution.Presentation.dtos.CompleteChoreRequest;
import org.example.housematesolution.Presentation.dtos.CreateChoreRequest;
import org.example.housematesolution.Presentation.dtos.HousemateResponse;
import org.example.housematesolution.Presentation.dtos.RequestSwapRequest;
import org.example.housematesolution.Presentation.websocket.ChoreNotifier;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/houses/{houseId}/chores")
public class ChoreController {

    private final ChoreService choreService;
    private final ChoreNotifier choreNotifier;

    public ChoreController(ChoreService choreService, ChoreNotifier choreNotifier) {
        this.choreService = choreService;
        this.choreNotifier = choreNotifier;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ChoreResponse createChore(@PathVariable UUID houseId,
                                     @Valid @RequestBody CreateChoreRequest request) {
        Chore chore = choreService.createChore(
                request.name(), request.intervalDays(), request.effort(), houseId);
        return ChoreResponse.fromDomain(chore);
    }

    @GetMapping
    public List<ChoreResponse> getChores(@PathVariable UUID houseId) {
        List<Chore> chores = choreService.getChores(houseId);

        List<ChoreResponse> response = new ArrayList<>();
        for (Chore chore : chores) {
            response.add(ChoreResponse.fromDomain(chore));
        }
        return response;
    }

    // Who does the chore next, worked out from who did it before
    @GetMapping("/{choreId}/assignee")
    public HousemateResponse getAssignee(@PathVariable UUID houseId, @PathVariable UUID choreId) {
        User assignee = choreService.assignChore(houseId, choreId);
        return HousemateResponse.fromDomain(assignee);
    }

    // The current period: who has the chore and why, when it is due, and whether it is done
    @GetMapping("/{choreId}/turn")
    public ChoreTurnResponse getTurn(@PathVariable UUID houseId, @PathVariable UUID choreId) {
        return ChoreTurnResponse.fromDomain(choreService.getTurn(houseId, choreId));
    }

    // Marks the chore done for this period; doneById is the assignee, or a housemate covering for them
    @PostMapping("/{choreId}/completions")
    @ResponseStatus(HttpStatus.CREATED)
    public ChoreCompletionResponse completeChore(@PathVariable UUID houseId, @PathVariable UUID choreId,
                                                 @Valid @RequestBody CompleteChoreRequest request) {
        ChoreCompletion completion = choreService.completeChore(houseId, choreId, request.doneById());
        // After the service, so the change is saved first
        choreNotifier.choresChanged(houseId);
        return ChoreCompletionResponse.fromDomain(completion);
    }

    // The assignee can't do it this period; returns the housemate who gets it instead
    @PostMapping("/{choreId}/swaps")
    @ResponseStatus(HttpStatus.CREATED)
    public HousemateResponse requestSwap(@PathVariable UUID houseId, @PathVariable UUID choreId,
                                         @Valid @RequestBody RequestSwapRequest request) {
        User newAssignee = choreService.requestSwap(houseId, choreId, request.requestedById());
        choreNotifier.choresChanged(houseId);
        return HousemateResponse.fromDomain(newAssignee);
    }
}
