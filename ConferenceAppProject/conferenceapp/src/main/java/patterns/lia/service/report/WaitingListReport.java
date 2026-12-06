package patterns.lia.service.report;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Queue;

import patterns.lia.dao.ReportDao;
import patterns.lia.model.enums.ReportInput;
import patterns.lia.model.report.ParticipantRow;
import patterns.lia.model.report.ReportTable;
import patterns.lia.utilities.LanguageManager;

/**
 * Report 3: waiting list of the selected conference, in queue order.
 */
public class WaitingListReport implements ReportStrategy {

    private final ReportDao reportDao;

    public WaitingListReport(ReportDao reportDao) {
        this.reportDao = reportDao;
    }

    @Override
    public String getNameKey() {
        return "report.waitingList";
    }

    @Override
    public ReportInput getInput() {
        return ReportInput.CONFERENCE;
    }

    @Override
    public ReportTable generate(Long conferenceId) {
        LanguageManager lang = LanguageManager.get();
        //the DAO returns the waitlist in queue order and poll() takes the next person in line
        Queue<ParticipantRow> queue = new ArrayDeque<>(reportDao.findWaitingList(conferenceId));
        List<List<String>> rows = new ArrayList<>();
        int place = 1;
        while (!queue.isEmpty()) {
            ParticipantRow p = queue.poll();
            rows.add(List.of(String.valueOf(place++), p.getFullName(), p.getEmail(), lang.formatDateTime(p.getRegisteredAt())));
        }
        return new ReportTable(columns("column.position", "column.name", "column.email", "column.registeredAt"), rows);
    }
}
