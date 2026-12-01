package patterns.lia.service.report;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;
import java.util.stream.Collectors;

import patterns.lia.dao.ReportDao;
import patterns.lia.model.enums.RegistrationStatus;
import patterns.lia.model.enums.ReportInput;
import patterns.lia.model.report.RegistrationRow;
import patterns.lia.model.report.ReportTable;
import patterns.lia.utilities.LanguageManager;

/**
 * Report 4: confirmed and wait-listed conferences of the selected participant.
 */
public class ParticipantRegistrationsReport implements ReportStrategy {

    private final ReportDao reportDao;

    public ParticipantRegistrationsReport(ReportDao reportDao) {
        this.reportDao = reportDao;
    }

    @Override
    public String getNameKey() {
        return "report.participantRegistrations";
    }

    @Override
    public ReportInput getInput() {
        return ReportInput.PARTICIPANT;
    }

    @Override
    public ReportTable generate(Long userId) {
        LanguageManager lang = LanguageManager.get();

        //sort by start date, then group by status in a TreeMap so confirmed registrations come before waitlisted ones
        Map<RegistrationStatus, List<RegistrationRow>> byStatus = reportDao.findRegistrationsOfParticipant(userId).stream()
                .sorted(Comparator.comparing(RegistrationRow::getStart))
                .collect(Collectors.groupingBy(RegistrationRow::getStatus, TreeMap::new, Collectors.toList()));

        List<List<String>> rows = byStatus.values().stream()
                .flatMap(List::stream)
                .map(r -> List.of(r.getTitle(), lang.formatDateTime(r.getStart()), lang.formatDateTime(r.getEnd()), lang.get("status." + r.getStatus()), Objects.toString(r.getWaitlistPosition(), "")))
                .toList();
        return new ReportTable(columns("column.conference", "column.start", "column.end", "column.status", "column.position"), rows);
    }
}
