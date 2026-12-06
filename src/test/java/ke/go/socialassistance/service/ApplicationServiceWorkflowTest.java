package ke.go.socialassistance.service;

import ke.go.socialassistance.audit.AuditEventRepository;
import ke.go.socialassistance.domain.*;
import ke.go.socialassistance.notification.NotificationOutboxRepository;
import ke.go.socialassistance.repository.*;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import java.util.List;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ApplicationServiceWorkflowTest {
 private final SocialApplicationRepository applications=mock(SocialApplicationRepository.class);
 private final ApplicationService service=new ApplicationService(applications,mock(ProgrammeRepository.class),mock(VillageRepository.class),
  mock(AuditEventRepository.class),mock(NotificationOutboxRepository.class),mock(WorkflowIdempotencyKeyRepository.class),new SimpleMeterRegistry());
 @AfterEach void clearSecurity(){SecurityContextHolder.clearContext();}
 private void approver(){SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken("reviewer","n/a",List.of(new SimpleGrantedAuthority("ROLE_APPROVER"))));}
 @Test void approvalCannotStartFromDraft(){SocialApplication a=mock(SocialApplication.class);when(a.getStatus()).thenReturn(ApplicationStatus.DRAFT);when(applications.findById(7)).thenReturn(Optional.of(a));approver();
  BusinessException ex=assertThrows(BusinessException.class,()->service.transition(7,"approve",null,"reviewer","approval-attempt-1"));
  assertEquals(HttpStatus.CONFLICT,ex.getStatus());verify(a,never()).transition(any(),any());
 }
 @Test void rejectionRequiresAReason(){SocialApplication a=mock(SocialApplication.class);when(a.getStatus()).thenReturn(ApplicationStatus.UNDER_REVIEW);when(applications.findById(7)).thenReturn(Optional.of(a));approver();
  BusinessException ex=assertThrows(BusinessException.class,()->service.transition(7,"reject","  ","reviewer",null));
  assertEquals(HttpStatus.BAD_REQUEST,ex.getStatus());verify(a,never()).transition(any(),any());
 }
 @Test void staleVersionIsRejectedBeforeUpdate(){SocialApplication a=mock(SocialApplication.class);when(a.getVersion()).thenReturn(4L);when(applications.findById(7)).thenReturn(Optional.of(a));
  BusinessException ex=assertThrows(BusinessException.class,()->service.update(7,null,"owner",3L));
  assertEquals(HttpStatus.CONFLICT,ex.getStatus());verify(a,never()).update(any(),any(),any(),any(),any(),any(),any(),any(),any(),any(),any(),any(),any(),any());
 }

 @Test void dataEntryOfficerCannotApprove(){SocialApplication a=mock(SocialApplication.class);when(a.getStatus()).thenReturn(ApplicationStatus.UNDER_REVIEW);when(applications.findById(7)).thenReturn(Optional.of(a));
  SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken("entry","n/a",List.of(new SimpleGrantedAuthority("ROLE_DATA_ENTRY_OFFICER"))));
  BusinessException ex=assertThrows(BusinessException.class,()->service.transition(7,"approve",null,"entry","approval-attempt-2"));
  assertEquals(HttpStatus.FORBIDDEN,ex.getStatus());verify(a,never()).transition(any(),any());
 }
}
