package org.example.housematesolution.Business.domain;

// One credit per chore a housemate actually did this month; covering for someone earns the credit,
// a missed chore earns none. Credits reset on the 1st of every month.
public record HousemateCredits(User housemate, long credits) {
}
