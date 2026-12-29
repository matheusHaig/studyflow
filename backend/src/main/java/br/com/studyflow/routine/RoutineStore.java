package br.com.studyflow.routine;

import java.util.HashMap;

import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

@Repository
@Profile({"local", "prod"})
class RoutineStore {
    private final JdbcTemplate sql;

    RoutineStore(JdbcTemplate sql) {
        this.sql = sql;
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    Routine read(long owner) {
        var version = sql.queryForObject("select coalesce((select version from weekly_routine where owner_id = ?), 0)",
                Long.class, owner);
        var blocks = sql.query("""
                select subject_id, day_of_week, start_minute, end_minute
                from routine_block where owner_id = ? order by day_of_week, start_minute
                """, (row, index) -> new Routine.Block(row.getLong(1), row.getInt(2),
                row.getInt(3), row.getInt(4)), owner);
        var colors = new HashMap<Long, String>();
        sql.query("select subject_id, color from routine_subject_color where owner_id = ?",
                row -> { colors.put(row.getLong(1), row.getString(2)); }, owner);
        return new Routine(version, blocks, colors);
    }

    @Transactional
    Routine replace(long owner, Routine routine) {
        // The conditional update serializes writes from different tabs of the same account.
        if (routine.version() == 0) {
            sql.update("insert into weekly_routine (owner_id) values (?) on conflict do nothing", owner);
        }
        int changed = sql.update("""
                update weekly_routine set version = version + 1
                where owner_id = ? and version = ?
                """, owner, routine.version());
        if (changed == 0) {
            throw new StaleRoutine();
        }
        sql.update("delete from routine_block where owner_id = ?", owner);
        for (var block : routine.blocks()) {
            int inserted = sql.update("""
                    insert into routine_block (owner_id, day_of_week, start_minute, end_minute, subject_id)
                    select ?, ?, ?, ?, id from catalog_subject
                    where id = ? and (owner_id is null or owner_id = ?)
                    """, owner, block.day(), block.start(), block.end(), block.subjectId(), owner);
            if (inserted == 0) {
                throw new InvalidSubject();
            }
        }
        if (routine.colors() != null) {
            for (var entry : routine.colors().entrySet()) {
                int changedColor = sql.update("""
                        insert into routine_subject_color (owner_id, subject_id, color)
                        select ?, id, ? from catalog_subject
                        where id = ? and (owner_id is null or owner_id = ?)
                        on conflict (owner_id, subject_id) do update set color = excluded.color
                        """, owner, entry.getValue(), entry.getKey(), owner);
                if (changedColor == 0) {
                    throw new InvalidSubject();
                }
            }
        }
        return read(owner);
    }

    static final class StaleRoutine extends RuntimeException {}
    static final class InvalidSubject extends RuntimeException {}
}
