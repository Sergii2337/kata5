package software.ulpgc.domain;

public record Message(Participant sender, String roomId, String text) {
}
