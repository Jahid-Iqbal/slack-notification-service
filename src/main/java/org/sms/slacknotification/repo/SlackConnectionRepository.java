package org.sms.slacknotification.repo;

import org.sms.slacknotification.entity.SlackConnection;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface SlackConnectionRepository extends JpaRepository<SlackConnection, Long> {

    Optional<SlackConnection> findBySystemUserId(Long userId);
}
