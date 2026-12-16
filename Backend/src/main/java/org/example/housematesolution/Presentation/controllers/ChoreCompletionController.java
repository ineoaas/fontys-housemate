package org.example.housematesolution.Presentation.controllers;

import org.example.housematesolution.Business.domain.ChoreCompletion;
import org.example.housematesolution.Business.services.ChoreService;
import org.example.housematesolution.Presentation.dtos.ChoreCompletionResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

// The house's chore history; a sibling of /chores so it can't be mistaken for a chore id
@RestController
@RequestMapping("/houses/{houseId}/chore-completions")
public class ChoreCompletionController {

    private final ChoreService choreService;

    public ChoreCompletionController(ChoreService choreService) {
        this.choreService = choreService;
    }

    // Newest first; choreId and doneById are optional filters
    @GetMapping
    public List<ChoreCompletionResponse> getChoreHistory(@PathVariable UUID houseId,
                                                         @RequestParam(required = false) UUID choreId,
                                                         @RequestParam(required = false) UUID doneById) {
        List<ChoreCompletion> completions = choreService.getChoreHistory(houseId, choreId, doneById);

        List<ChoreCompletionResponse> response = new ArrayList<>();
        for (ChoreCompletion completion : completions) {
            response.add(ChoreCompletionResponse.fromDomain(completion));
        }
        return response;
    }
}
