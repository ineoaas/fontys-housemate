package org.example.housematesolution.Business.domain.rotation;

// Why a housemate got a chore, shown to the house so the split feels fair and not arbitrary
public enum AssignmentReason {
    ONLY_CANDIDATE,
    FEWEST_OF_THIS_CHORE,
    FEWEST_CHORES_OVERALL,
    LONGEST_SINCE_LAST_DONE,
    JOINED_EARLIEST,
    // The housemate(s) before them in line asked for a swap this period
    SWAPPED_IN
}
