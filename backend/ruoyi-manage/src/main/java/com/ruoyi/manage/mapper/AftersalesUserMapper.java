package com.ruoyi.manage.mapper;

import java.util.List;
import com.ruoyi.common.core.domain.entity.SysUser;

/**
 * 售后用户 Mapper 接口
 * 专门用于查询售后工程师，绕过数据权限过滤
 * 
 * @author ruoyi
 */
public interface AftersalesUserMapper {
    /**
     * 查询所有售后工程师（nick_name包含"售后工程师"的用户）
     * 注意：此方法不包含数据权限过滤，确保boss/admin角色可以读取所有用户
     * 
     * @return 售后工程师列表
     */
    List<SysUser> selectEngineersList();
}









