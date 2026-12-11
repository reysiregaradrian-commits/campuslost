package org.delcom.ifs25018springbootcampuslost.domain.repository;

import org.delcom.ifs25018springbootcampuslost.domain.entity.Role;
import org.delcom.ifs25018springbootcampuslost.domain.entity.User;

import java.util.Optional;

public interface IUserRepository extends IRepository<User, Integer> {

    Optional<User> findByUsername(String username);

    User saveNew(String username, String passwordHash, String fullName, Role role);
}

