package com.foudhaili.users.service;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Optional;
import java.util.Random;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

import com.foudhaili.users.entities.Role;
import com.foudhaili.users.entities.User;
import com.foudhaili.users.repos.RoleRepository;
import com.foudhaili.users.repos.UserRepository;
import com.foudhaili.users.service.exceptions.EmailAlreadyExistsException;
import com.foudhaili.users.service.exceptions.ExpiredTokenException;
import com.foudhaili.users.service.exceptions.InvalidTokenException;
import com.foudhaili.users.service.register.RegistationRequest;
import com.foudhaili.users.service.register.VerificationToken;
import com.foudhaili.users.service.register.VerificationTokenRepository;
import com.foudhaili.users.util.EmailSender;

import jakarta.transaction.Transactional;

@Transactional
@Service
public class UserServiceImpl implements UserService {

	@Autowired
	UserRepository userRep;

	@Autowired
	RoleRepository roleRep;

	@Autowired
	BCryptPasswordEncoder bCryptPasswordEncoder;
	
	@Autowired
	VerificationTokenRepository verificationTokenRepo;
	
	@Autowired
	EmailSender emailSender;

	@Override
	public User saveUser(User user) {

		user.setPassword(bCryptPasswordEncoder.encode(user.getPassword()));
		return userRep.save(user);
	}

	@Override
	public User addRoleToUser(String username, String rolename) {
		User usr = userRep.findByUsername(username);
		Role r = roleRep.findByRole(rolename);

		usr.getRoles().add(r);
		return usr;
	}

	@Override
	public Role addRole(Role role) {
		return roleRep.save(role);
	}

	@Override
	public User findUserByUsername(String username) {
		return userRep.findByUsername(username);
	}

	@Override
	public List<User> findAllUsers() {
		return userRep.findAll();
	}

	@Override
	public User registerUser(RegistationRequest request) {
	    Optional<User> optionaluser = userRep.findByEmail(request.getEmail());
	    if (optionaluser.isPresent())
	        throw new EmailAlreadyExistsException("email déjà existant!");

	    User newUser = new User();
	    newUser.setUsername(request.getUsername());
	    newUser.setEmail(request.getEmail());
	    newUser.setPassword(bCryptPasswordEncoder.encode(request.getPassword()));
	    newUser.setEnabled(false);
	    
	    // Save user first
	    userRep.save(newUser);

	    // Add default USER role
	    Role r = roleRep.findByRole("USER");
	    List<Role> roles = new ArrayList<>();
	    roles.add(r);
	    newUser.setRoles(roles);

	    // Generate verification code
	    String code = this.generateCode();
	     
	    VerificationToken token = new VerificationToken(code, newUser);
	    verificationTokenRepo.save(token);
	    
	    // Send email - but don't break registration if it fails
	    try {
	        sendEmailUser(newUser, token.getToken());
	    } catch (Exception e) {
	        // Log the error but continue with registration
	        System.err.println("Email sending failed, but user registered: " + e.getMessage());
	        // You can implement retry logic or manual activation here
	    }

	    return userRep.save(newUser);
	}
	
	public String  generateCode() { 
	     Random random = new Random(); 
	     Integer code = 100000 + random.nextInt(900000);  
	      
	     return code.toString(); 
	 }
	
	public void sendEmailUser(User u, String code) { 
	    String emailBody ="Bonjour "+ "<h1>"+u.getUsername() +"</h1>" + 
	       " Votre code de validation est "+"<h1>"+code+"</h1>";   
	  emailSender.sendEmail(u.getEmail(), emailBody); 
	 }
	@Override 
	 public User validateToken(String code) {  
	   VerificationToken token = verificationTokenRepo.findByToken(code); 
	         if(token == null){ 
	          throw new InvalidTokenException("Invalid Token"); 
	         } 
	        
	         User user = token.getUser(); 
	         Calendar calendar = Calendar.getInstance(); 
	if ((token.getExpirationTime().getTime() - calendar.getTime().getTime()) <= 0){ 
	          verificationTokenRepo.delete(token); 
	          throw new ExpiredTokenException("expired Token"); 
	         } 
	         user.setEnabled(true); 
	         userRep.save(user); 
	         return user; 
	 } 
}
