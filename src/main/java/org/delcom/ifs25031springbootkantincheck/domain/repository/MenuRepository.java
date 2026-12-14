package org.delcom.ifs25031springbootkantincheck.domain.repository;

import org.delcom.ifs25031springbootkantincheck.domain.entity.MenuEntity;

public interface MenuRepository extends IRepository<MenuEntity, Long> {

    MenuEntity save(MenuEntity entity);

    MenuEntity update(MenuEntity entity);
}
