package dev.jcasaslopez.user.mapper;

import org.springframework.stereotype.Component;

import dev.jcasaslopez.classroom.shared.event.NotificationEvent;
import dev.jcasaslopez.user.entity.NotificationOutbox;

@Component
public class NotificationOutboxMapper {
	
	public NotificationOutbox toEntity(NotificationEvent notificationEvent) {
		return (new NotificationOutbox 
				(		notificationEvent.subject(),
						notificationEvent.message(),
						notificationEvent.emailAddress()
						));
	}

	public NotificationEvent toKafkaRecord(NotificationOutbox failedNotificationEvent) { 
		return (new NotificationEvent 
				(failedNotificationEvent.getSubject(),
						failedNotificationEvent.getMessage(),
						failedNotificationEvent.getEmailAddress()
						));
	}

}
