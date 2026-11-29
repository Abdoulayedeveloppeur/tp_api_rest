package sn.edu.isepat.dbe6.tp_api_rest.dto;

import sn.edu.isepat.dbe6.tp_api_rest.entity.Role;
import sn.edu.isepat.dbe6.tp_api_rest.entity.User;

public record UserResponse(Long id, String name, String email, Role role) {

    public static UserResponse from(User user) {
        return new UserResponse(user.getId(), user.getName(), user.getEmail(), user.getRole());
    }
}