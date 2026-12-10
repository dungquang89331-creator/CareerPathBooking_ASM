package poly.edu.careerpath.service;

import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.*;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import poly.edu.careerpath.entity.*;
import poly.edu.careerpath.repository.*;
import poly.edu.careerpath.notification.EmailService;
import poly.edu.careerpath.exception.BusinessException;
import poly.edu.careerpath.util.CredentialStamp;
import java.time.*;import java.util.*;
import static org.mockito.Mockito.*;
import static org.junit.jupiter.api.Assertions.*;

class PasswordResetServiceTest {
    AccountRepository accounts=mock(AccountRepository.class);
    PasswordResetRequestRepository requests=mock(PasswordResetRequestRepository.class);
    AccountPasswordService passwords=mock(AccountPasswordService.class);
    EmailService email=mock(EmailService.class);
    RecoveryMailQueue queue=mock(RecoveryMailQueue.class);
    PasswordResetService service=new PasswordResetService(accounts,requests,passwords,email,queue);
    Account a=new Account(); PasswordResetRequest row; String code;
    @BeforeEach void setup(){
        a.setUsername("student");a.setEmail("user@example.com");a.setPassword("oldHash");a.setRole("CUSTOMER");a.setEmailVerified(true);
        when(email.isEnabled()).thenReturn(true);ReflectionTestUtils.setField(service,"otpKey","test-only-random-like-secret-32-characters");
        when(accounts.lockByEmail(a.getEmail())).thenReturn(Optional.of(a));
        when(requests.save(any(PasswordResetRequest.class))).thenAnswer(i->{row=i.getArgument(0);return row;});
        doAnswer(i->{code=i.getArgument(1);return null;}).when(queue).submit(anyString(),anyString(),anyString());
        TransactionSynchronizationManager.initSynchronization();
    }
    @AfterEach void done(){TransactionSynchronizationManager.clearSynchronization();}
    private void commitCallbacks(){TransactionSynchronizationManager.getSynchronizations().forEach(s->s.afterCommit());}
    private String start(){return start(PasswordResetService.RESET,null);}
    private String start(String purpose,String actor){String id=service.request(a.getEmail(),purpose,actor);commitCallbacks();when(requests.findById(id)).thenReturn(Optional.of(row));when(requests.findByAccount_UsernameAndUsedAtIsNull(a.getUsername())).thenReturn(List.of(row));return id;}
    private String verifyCode(String id){return service.verify(a.getEmail(),id,code,PasswordResetService.RESET,null);}
    @Test void requestCreatesHashedSixDigitCode(){String id=start();assertEquals(id,row.getId());assertTrue(code.matches("[0-9]{6}"));assertEquals(64,row.getOtpHash().length());assertNotEquals(code,row.getOtpHash());assertEquals(5,Duration.between(row.getCreatedAt(),row.getExpiresAt()).toMinutes());}
    @Test void normalizesEmail(){service.request(" USER@EXAMPLE.COM ",PasswordResetService.RESET,null);verify(accounts).lockByEmail("user@example.com");}
    @NullAndEmptySource @ValueSource(strings={" ","bad","bad@","a@b","a b@example.com"}) @ParameterizedTest void rejectsInvalidAddress(String address){assertThrows(BusinessException.class,()->service.request(address,PasswordResetService.RESET,null));verifyNoInteractions(requests,queue);}
    @Test void unknownEmailGetsNeutralChallenge(){assertNotNull(service.request("unknown@example.com",PasswordResetService.RESET,null));commitCallbacks();verifyNoInteractions(requests,queue);}
    @Test void inactiveAccountGetsNoCode(){a.setActive(false);service.request(a.getEmail(),PasswordResetService.RESET,null);commitCallbacks();verifyNoInteractions(requests,queue);}
    @Test void unverifiedAccountGetsNoResetCode(){a.setEmailVerified(false);service.request(a.getEmail(),PasswordResetService.RESET,null);commitCallbacks();verifyNoInteractions(requests,queue);}
    @Test void verifiesOwnEmail(){a.setEmailVerified(false);String id=start(PasswordResetService.VERIFY,"student");assertNull(service.verify(a.getEmail(),id,code,PasswordResetService.VERIFY,"student"));assertTrue(a.getEmailVerified());assertNotNull(row.getUsedAt());}
    @Test void cannotVerifyOtherAccountsEmail(){service.request(a.getEmail(),PasswordResetService.VERIFY,"other");commitCallbacks();verifyNoInteractions(requests,queue);}
    @Test void disabledMailFailsClosed(){when(email.isEnabled()).thenReturn(false);assertThrows(BusinessException.class,this::start);}
    @Test void missingSecretFailsClosed(){ReflectionTestUtils.setField(service,"otpKey","");assertThrows(BusinessException.class,this::start);}
    @Test void cooldownDoesNotSendAgain(){String id=start();when(requests.findTopByAccount_UsernameOrderByCreatedAtDesc(a.getUsername())).thenReturn(Optional.of(row));assertEquals(id,service.request(a.getEmail(),PasswordResetService.RESET,null));verify(queue,times(1)).submit(anyString(),anyString(),anyString());}
    @Test void accountHourlyLimit(){when(requests.countByAccount_UsernameAndCreatedAtAfter(eq("student"),any())).thenReturn(5L);service.request(a.getEmail(),PasswordResetService.RESET,null);commitCallbacks();verifyNoInteractions(queue);}
    @Test void validOtpYieldsHashedResetGrant(){String id=start();String token=verifyCode(id);assertEquals(43,token.length());assertEquals(CredentialStamp.digest(token),row.getResetTokenHash());assertNotNull(row.getVerifiedAt());}
    @NullAndEmptySource @ValueSource(strings={"123","abcdef","1234567"," 12345"}) @ParameterizedTest void invalidOtpIncrementsCounter(String wrong){String id=start();assertThrows(BusinessException.class,()->service.verify(a.getEmail(),id,wrong,PasswordResetService.RESET,null));assertEquals(1,row.getFailedAttempts());}
    @Test void fiveWrongAttemptsConsumeRequest(){String id=start();String wrong=code.equals("000000")?"111111":"000000";for(int i=0;i<5;i++)assertThrows(BusinessException.class,()->service.verify(a.getEmail(),id,wrong,PasswordResetService.RESET,null));assertEquals(5,row.getFailedAttempts());assertNotNull(row.getUsedAt());assertThrows(BusinessException.class,()->verifyCode(id));}
    @Test void expiredOtpRejected(){String id=start();row.setExpiresAt(LocalDateTime.now(Clock.systemUTC()).minusSeconds(1));assertThrows(BusinessException.class,()->verifyCode(id));}
    @Test void otpReplayRejected(){String id=start();verifyCode(id);assertThrows(BusinessException.class,()->verifyCode(id));}
    @Test void usedOtpRejected(){String id=start();row.setUsedAt(LocalDateTime.now(Clock.systemUTC()));assertThrows(BusinessException.class,()->verifyCode(id));}
    @Test void passwordChangeInvalidatesOldChallenge(){String id=start();a.setPassword("changedHash");assertThrows(BusinessException.class,()->verifyCode(id));}
    @Test void inactiveAfterIssueRejected(){String id=start();a.setActive(false);assertThrows(BusinessException.class,()->verifyCode(id));}
    @Test void wrongPurposeRejected(){String id=start();assertThrows(BusinessException.class,()->service.verify(a.getEmail(),id,code,PasswordResetService.VERIFY,"student"));}
    @Test void unknownChallengeRejected(){assertThrows(BusinessException.class,()->verifyCode("missing"));}
    @Test void resetBeforeVerificationRejected(){String id=start();assertThrows(BusinessException.class,()->service.reset(a.getEmail(),id,"forged","NewPass123","NewPass123"));}
    @Test void wrongTokenRejected(){String id=start();verifyCode(id);assertThrows(BusinessException.class,()->service.reset(a.getEmail(),id,"forged","NewPass123","NewPass123"));}
    @Test void expiredGrantRejected(){String id=start();String token=verifyCode(id);row.setResetTokenExpiresAt(LocalDateTime.now(Clock.systemUTC()).minusSeconds(1));assertThrows(BusinessException.class,()->service.reset(a.getEmail(),id,token,"NewPass123","NewPass123"));}
    @Test void mismatchRejected(){String id=start();String token=verifyCode(id);assertThrows(BusinessException.class,()->service.reset(a.getEmail(),id,token,"NewPass123","otherpass"));}
    @ValueSource(strings={"","1234567","aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa"}) @ParameterizedTest void invalidNewPasswordRejected(String password){String id=start();String token=verifyCode(id);assertThrows(BusinessException.class,()->service.reset(a.getEmail(),id,token,password,password));}
    @ValueSource(strings={"ADMIN","CUSTOMER","CONSULTANT"}) @ParameterizedTest void resetPreservesRoleAndInvalidatesGrant(String role){a.setRole(role);String id=start();String token=verifyCode(id);when(passwords.encode("NewPass123")).thenReturn("newHash");service.reset(a.getEmail(),id,token,"NewPass123","NewPass123");assertEquals("newHash",a.getPassword());assertEquals(role,a.getRole());assertNotNull(row.getUsedAt());assertThrows(BusinessException.class,()->service.reset(a.getEmail(),id,token,"OtherPass123","OtherPass123"));}
    @Test void samePasswordRejected(){String id=start();String token=verifyCode(id);when(passwords.matches("OldPass123","oldHash")).thenReturn(true);assertThrows(BusinessException.class,()->service.reset(a.getEmail(),id,token,"OldPass123","OldPass123"));}
}
