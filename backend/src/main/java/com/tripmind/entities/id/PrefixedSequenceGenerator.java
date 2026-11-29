package com.tripmind.entities.id;

import org.hibernate.engine.spi.SharedSessionContractImplementor;
import org.hibernate.generator.BeforeExecutionGenerator;
import org.hibernate.generator.EventType;
import org.hibernate.generator.EventTypeSets;
import org.hibernate.id.factory.spi.CustomIdGeneratorCreationContext;

import java.lang.reflect.Member;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.EnumSet;

/**
 * Bộ sinh khoá chính dạng {@code <PREFIX><7 chữ số>} dựa trên PostgreSQL sequence.
 */
public class PrefixedSequenceGenerator implements BeforeExecutionGenerator {

    private final String prefix;
    private final String nextValSql;

    public PrefixedSequenceGenerator(PrefixedId config, Member annotatedMember, CustomIdGeneratorCreationContext context) {
        this.prefix = config.prefix();
        this.nextValSql = "SELECT nextval('" + config.sequence() + "')";
    }

    @Override
    public EnumSet<EventType> getEventTypes() {
        return EventTypeSets.INSERT_ONLY;
    }

    @Override
    public Object generate(SharedSessionContractImplementor session, Object owner, Object currentValue, EventType eventType) {
        if (currentValue != null) {
            return currentValue;
        }
        long seq = session.doReturningWork(conn -> {
            try (PreparedStatement ps = conn.prepareStatement(nextValSql);
                 ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getLong(1);
            }
        });
        return prefix + String.format("%07d", seq);
    }
}
