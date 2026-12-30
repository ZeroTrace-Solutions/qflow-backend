package tech.ztsolutions.qflow.exam.dto;

import java.time.Instant;
import java.util.UUID;

import tech.ztsolutions.qflow.domain.entity.LeaderBoard;

public record LeaderBoardEntryResponse(
		UUID examId,
		UUID studentId,
		String studentName,
		UUID bestAttemptId,
		int score,
		Integer timeTakenMins,
		Instant loggedIn,
		Instant finishedIn
) {

	public static LeaderBoardEntryResponse from(LeaderBoard entry) {
		return new LeaderBoardEntryResponse(
				entry.getExam().getId(),
				entry.getStudent().getUserId(),
				entry.getStudent().getName(),
				entry.getBestAttempt() != null ? entry.getBestAttempt().getId() : null,
				entry.getScore(),
				entry.getTimeTakenMins(),
				entry.getLoggedIn(),
				entry.getFinishedIn()
		);
	}
}
