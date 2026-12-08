package mg.itu.rh.assistant.service;

import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class BriefingManagerJob {

    private final AssistantContenuService service;

    @Scheduled(cron = "0 0 6 * * MON")
    public void genererBriefingsHebdomadaires() {
        service.genererBriefingsHebdomadaires();
    }
}
