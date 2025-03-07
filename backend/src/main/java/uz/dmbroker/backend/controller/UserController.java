package uz.dmbroker.backend.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import uz.dmbroker.backend.entity.User;
import uz.dmbroker.backend.service.UserService;

import java.util.HashMap;
import java.util.Map;

@RestController
@CrossOrigin
@RequestMapping("api/v1/user")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    @PostMapping("/save")
    public ResponseEntity<?> saveUser(@RequestBody User user){
        Map<String, Object> map = new HashMap<>();
        User userCreated = userService.save(user);
        map.put("newUser", userCreated);
        return ResponseEntity.ok(map);
    }
}
