/*
 * Copyright (c) 2021-2025 Kingsrook, LLC
 * SPDX-License-Identifier: Apache-2.0
 */

/*
 * QQQ - Low-code Application Framework for Engineers.
 * Copyright (C) 2021-2025.  Kingsrook, LLC
 * 651 N Broad St Ste 205 # 6917 | Middletown DE 19709 | United States
 * contact@kingsrook.com
 * https://github.com/Kingsrook/
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.kingsrook.qbits.userrolepermissions.utils;


import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import com.kingsrook.qbits.userrolepermissions.BaseTest;
import com.kingsrook.qbits.userrolepermissions.model.Permission;
import com.kingsrook.qbits.userrolepermissions.model.Role;
import com.kingsrook.qbits.userrolepermissions.model.RolePermissionInt;
import com.kingsrook.qbits.userrolepermissions.model.User;
import com.kingsrook.qbits.userrolepermissions.model.UserPermissionInt;
import com.kingsrook.qbits.userrolepermissions.model.UserRoleInt;
import com.kingsrook.qqq.backend.core.actions.tables.DeleteAction;
import com.kingsrook.qqq.backend.core.actions.tables.InsertAction;
import com.kingsrook.qqq.backend.core.actions.tables.UpdateAction;
import com.kingsrook.qqq.backend.core.exceptions.QException;
import com.kingsrook.qqq.backend.core.model.actions.tables.delete.DeleteInput;
import com.kingsrook.qqq.backend.core.model.actions.tables.insert.InsertInput;
import com.kingsrook.qqq.backend.core.model.actions.tables.update.UpdateInput;
import com.kingsrook.qqq.backend.core.model.data.QRecord;
import com.kingsrook.qqq.backend.core.utils.CollectionUtils;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;


/*******************************************************************************
 ** Unit test for PermissionsUtils 
 *******************************************************************************/
class PermissionManagerTest extends BaseTest
{
   private PermissionManager permissionManager = PermissionManager.getInstance();



   /*******************************************************************************
    **
    *******************************************************************************/
   @BeforeEach
   void beforeEach()
   {
      permissionManager.flushAllCache();
   }



   /*******************************************************************************
    **
    *******************************************************************************/
   @Test
   void testNullAndEmptyInputs() throws QException
   {
      assertEquals(Set.of(), permissionManager.getEffectivePermissionsForUser(null));
      assertEquals(Set.of(), permissionManager.getEffectivePermissionsForRoles(null));
      assertEquals(Set.of(), permissionManager.getEffectivePermissionsForRoles(Collections.emptySet()));
   }



   /*******************************************************************************
    ** rely on all the flushing in UserPermissionIntCustomizer
    *******************************************************************************/
   @Test
   void testUserPermissionInt() throws QException
   {
      Map<String, Integer> permissionMap = insertPermissions();
      Integer              userId1       = insertUser("test1");
      Integer              userId2       = insertUser("test2");

      assertEquals(Set.of(), permissionManager.getEffectivePermissionsForUser(userId1));
      assertEquals(Set.of(), permissionManager.getEffectivePermissionsForUser(userId2));

      Integer userPermissionIntId = insertUserPermissionInt(userId1, permissionMap.get("a"));

      assertEquals(Set.of("a"), permissionManager.getEffectivePermissionsForUser(userId1));

      new UpdateAction().execute(new UpdateInput(UserPermissionInt.TABLE_NAME).withRecord(new UserPermissionInt()
         .withId(userPermissionIntId).withPermissionId(permissionMap.get("b")).toQRecordOnlyChangedFields(true)));
      assertEquals(Set.of("b"), permissionManager.getEffectivePermissionsForUser(userId1));

      new UpdateAction().execute(new UpdateInput(UserPermissionInt.TABLE_NAME).withRecord(new UserPermissionInt()
         .withId(userPermissionIntId).withUserId(userId2).toQRecordOnlyChangedFields(true)));
      assertEquals(Set.of(), permissionManager.getEffectivePermissionsForUser(userId1));
      assertEquals(Set.of("b"), permissionManager.getEffectivePermissionsForUser(userId2));

      new UpdateAction().execute(new UpdateInput(UserPermissionInt.TABLE_NAME).withRecord(new UserPermissionInt()
         .withId(userPermissionIntId).withUserId(userId1).toQRecordOnlyChangedFields(true)));
      assertEquals(Set.of("b"), permissionManager.getEffectivePermissionsForUser(userId1));
      assertEquals(Set.of(), permissionManager.getEffectivePermissionsForUser(userId2));

      new DeleteAction().execute(new DeleteInput(UserPermissionInt.TABLE_NAME).withPrimaryKey(userPermissionIntId));
      assertEquals(Set.of(), permissionManager.getEffectivePermissionsForUser(userId1));

      insertUserPermissionInt(userId1, permissionMap.get("a"));
      insertUserPermissionInt(userId1, permissionMap.get("b"));
      insertUserPermissionInt(userId1, permissionMap.get("c"));
      assertEquals(Set.of("a", "b", "c"), permissionManager.getEffectivePermissionsForUser(userId1));
   }



   /*******************************************************************************
    ** relies on cache flushes from RolePermissionIntCustomizer
    *******************************************************************************/
   @Test
   void testAddingUserRoleIntThenRolePermissionIntThenDeletingRolePermissionInt() throws QException
   {
      Map<String, Integer> permissionMap = insertPermissions();
      Integer              userId        = insertUser("test1");

      assertEquals(Set.of(), permissionManager.getEffectivePermissionsForUser(userId));

      Integer roleId              = insertRole("Test 1");
      Integer userRoleIntId       = insertUserRoleInt(userId, roleId);
      Integer rolePermissionIntId = insertRolePermissionInt(roleId, permissionMap.get("b"));

      assertEquals(Set.of("b"), permissionManager.getEffectivePermissionsForUser(userId));

      new DeleteAction().execute(new DeleteInput(RolePermissionInt.TABLE_NAME).withPrimaryKey(rolePermissionIntId));
      assertEquals(Set.of(), permissionManager.getEffectivePermissionsForUser(userId));
   }



   /*******************************************************************************
    ** relies on cache flushes from UserRoleIntCustomizer
    *******************************************************************************/
   @Test
   void testAddingRolePermissionIntThenUserRoleIntThenDeletingUserRoleInt() throws QException
   {
      Map<String, Integer> permissionMap = insertPermissions();
      Integer              userId        = insertUser("test1");

      assertEquals(Set.of(), permissionManager.getEffectivePermissionsForUser(userId));

      Integer roleId              = insertRole("Test 1");
      Integer rolePermissionIntId = insertRolePermissionInt(roleId, permissionMap.get("c"));
      Integer userRoleIntId       = insertUserRoleInt(userId, roleId);

      assertEquals(Set.of("c"), permissionManager.getEffectivePermissionsForUser(userId));

      new DeleteAction().execute(new DeleteInput(UserRoleInt.TABLE_NAME).withPrimaryKey(userRoleIntId));
      assertEquals(Set.of(), permissionManager.getEffectivePermissionsForUser(userId));
   }



   /*******************************************************************************
    ** relies on cache flushes from UserRoleIntCustomizer
    *******************************************************************************/
   @Test
   void testUpdatesToUserRoleInt() throws QException
   {
      Map<String, Integer> permissionMap = insertPermissions();
      Integer              userId1       = insertUser("test1");
      Integer              userId2       = insertUser("test2");

      assertEquals(Set.of(), permissionManager.getEffectivePermissionsForUser(userId1));
      assertEquals(Set.of(), permissionManager.getEffectivePermissionsForUser(userId2));

      Integer roleIdA              = insertRole("Test A");
      Integer rolePermissionIntIdA = insertRolePermissionInt(roleIdA, permissionMap.get("a"));
      Integer userRoleIntId        = insertUserRoleInt(userId1, roleIdA);

      Integer roleIdB              = insertRole("Test B");
      Integer rolePermissionIntIdB = insertRolePermissionInt(roleIdB, permissionMap.get("b"));
      assertEquals(Set.of("a"), permissionManager.getEffectivePermissionsForUser(userId1));

      /////////////////////////////////////////
      // move the user from role A to role B //
      /////////////////////////////////////////
      new UpdateAction().execute(new UpdateInput(UserRoleInt.TABLE_NAME).withRecord(new UserRoleInt()
         .withId(userRoleIntId).withRoleId(roleIdB).toQRecordOnlyChangedFields(true)));
      assertEquals(Set.of("b"), permissionManager.getEffectivePermissionsForUser(userId1));

      /////////////////////////////////////////////////////////////////
      // switch the user-role-int to apply to user1 instead of user2 //
      /////////////////////////////////////////////////////////////////
      new UpdateAction().execute(new UpdateInput(UserRoleInt.TABLE_NAME).withRecord(new UserRoleInt()
         .withId(userRoleIntId).withUserId(userId2).toQRecordOnlyChangedFields(true)));
      assertEquals(Set.of(), permissionManager.getEffectivePermissionsForUser(userId1));
      assertEquals(Set.of("b"), permissionManager.getEffectivePermissionsForUser(userId2));
   }



   /*******************************************************************************
    **
    *******************************************************************************/
   @Test
   void testUpdatesToRolePermissionInt() throws QException
   {
      Map<String, Integer> permissionMap = insertPermissions();
      Integer              userId1       = insertUser("test1");
      Integer              userId2       = insertUser("test2");
      Integer              roleIdA       = insertRole("Test A");
      Integer              roleIdB       = insertRole("Test B");

      assertEquals(Set.of(), permissionManager.getEffectivePermissionsForUser(userId1));
      assertEquals(Set.of(), permissionManager.getEffectivePermissionsForUser(userId2));

      insertUserRoleInt(userId1, roleIdA);
      insertUserRoleInt(userId2, roleIdB);
      Integer rolePermissionIntId = insertRolePermissionInt(roleIdA, permissionMap.get("a"));
      assertEquals(Set.of("a"), permissionManager.getEffectivePermissionsForUser(userId1));
      assertEquals(Set.of(), permissionManager.getEffectivePermissionsForUser(userId2));

      //////////////////////////////////////////////
      // switch the int to a different permission //
      //////////////////////////////////////////////
      new UpdateAction().execute(new UpdateInput(RolePermissionInt.TABLE_NAME).withRecord(new RolePermissionInt()
         .withId(rolePermissionIntId).withPermissionId(permissionMap.get("b")).toQRecordOnlyChangedFields(true)));
      assertEquals(Set.of("b"), permissionManager.getEffectivePermissionsForUser(userId1));
      assertEquals(Set.of(), permissionManager.getEffectivePermissionsForUser(userId2));

      ////////////////////////////////////////////////////////////////////////
      // move the permission to a different role - our user1 should lose it //
      ////////////////////////////////////////////////////////////////////////
      new UpdateAction().execute(new UpdateInput(RolePermissionInt.TABLE_NAME).withRecord(new RolePermissionInt()
         .withId(rolePermissionIntId).withRoleId(roleIdB).toQRecordOnlyChangedFields(true)));
      assertEquals(Set.of(), permissionManager.getEffectivePermissionsForUser(userId1));
      assertEquals(Set.of("b"), permissionManager.getEffectivePermissionsForUser(userId2));
   }



   /*******************************************************************************
    ** commenting out the flushCacheForUpdatedUserIds in RolePermissionIntCustomizer
    ** postInsert wasn't failing until this test was added.
    *******************************************************************************/
   @Test
   void testInsertingUserRoleIntRequiresCacheFlush() throws QException
   {
      Map<String, Integer> permissionMap = insertPermissions();
      Integer              userId1       = insertUser("test1");
      Integer              roleIdA       = insertRole("Test A");
      Integer              roleIdB       = insertRole("Test B");

      assertEquals(Set.of(), permissionManager.getEffectivePermissionsForUser(userId1));

      insertUserRoleInt(userId1, roleIdA);
      insertUserRoleInt(userId1, roleIdB);

      insertRolePermissionInt(roleIdA, permissionMap.get("a"));
      assertEquals(Set.of("a"), permissionManager.getEffectivePermissionsForUser(userId1));

      insertRolePermissionInt(roleIdB, permissionMap.get("b"));
      assertEquals(Set.of("a", "b"), permissionManager.getEffectivePermissionsForUser(userId1));
   }



   /*******************************************************************************
    **
    *******************************************************************************/
   @Test
   void testGetPermissionsForRoleIds() throws QException
   {
      Map<String, Integer> permissionMap = insertPermissions();
      Integer              roleIdA       = insertRole("Test A");
      Integer              roleIdB       = insertRole("Test B");
      Integer              roleIdC       = insertRole("Test C");

      Set<Integer> setA   = Set.of(roleIdA);
      Set<Integer> setBC  = Set.of(roleIdB, roleIdC);
      Set<Integer> setABC = Set.of(roleIdA, roleIdB, roleIdC);

      assertEquals(Set.of(), permissionManager.getEffectivePermissionsForRoles(setA));
      assertEquals(Set.of(), permissionManager.getEffectivePermissionsForRoles(setBC));
      assertEquals(Set.of(), permissionManager.getEffectivePermissionsForRoles(setABC));

      Integer rolePermissionIntId = insertRolePermissionInt(roleIdA, permissionMap.get("a"));
      assertEquals(Set.of("a"), permissionManager.getEffectivePermissionsForRoles(setA));
      assertEquals(Set.of(), permissionManager.getEffectivePermissionsForRoles(setBC));
      assertEquals(Set.of("a"), permissionManager.getEffectivePermissionsForRoles(setABC));

      new UpdateAction().execute(new UpdateInput(RolePermissionInt.TABLE_NAME).withRecord(new RolePermissionInt()
         .withId(rolePermissionIntId).withPermissionId(permissionMap.get("b")).toQRecordOnlyChangedFields(true)));
      assertEquals(Set.of("b"), permissionManager.getEffectivePermissionsForRoles(setA));
      assertEquals(Set.of(), permissionManager.getEffectivePermissionsForRoles(setBC));
      assertEquals(Set.of("b"), permissionManager.getEffectivePermissionsForRoles(setABC));

      new UpdateAction().execute(new UpdateInput(RolePermissionInt.TABLE_NAME).withRecord(new RolePermissionInt()
         .withId(rolePermissionIntId).withRoleId(roleIdB).toQRecordOnlyChangedFields(true)));
      assertEquals(Set.of(), permissionManager.getEffectivePermissionsForRoles(setA));
      assertEquals(Set.of("b"), permissionManager.getEffectivePermissionsForRoles(setBC));
      assertEquals(Set.of("b"), permissionManager.getEffectivePermissionsForRoles(setABC));

      new DeleteAction().execute(new DeleteInput(RolePermissionInt.TABLE_NAME).withPrimaryKey(rolePermissionIntId));
      assertEquals(Set.of(), permissionManager.getEffectivePermissionsForRoles(setA));
      assertEquals(Set.of(), permissionManager.getEffectivePermissionsForRoles(setBC));
      assertEquals(Set.of(), permissionManager.getEffectivePermissionsForRoles(setABC));
   }



   /***************************************************************************
    **
    ***************************************************************************/
   private static Integer insertUserRoleInt(Integer userId, Integer roleId) throws QException
   {
      QRecord userRoleInt = new InsertAction().executeForRecord(new InsertInput(UserRoleInt.TABLE_NAME).withRecordEntity(new UserRoleInt().withUserId(userId).withRoleId(roleId)));
      Integer id          = userRoleInt.getValueInteger("id");
      return id;
   }



   /***************************************************************************
    **
    ***************************************************************************/
   private static Integer insertRolePermissionInt(Integer roleId, Integer permissionId) throws QException
   {
      QRecord rolePermissionInt = new InsertAction().executeForRecord(new InsertInput(RolePermissionInt.TABLE_NAME).withRecordEntity(new RolePermissionInt().withRoleId(roleId).withPermissionId(permissionId)));
      Integer id                = rolePermissionInt.getValueInteger("id");
      return id;
   }



   /***************************************************************************
    **
    ***************************************************************************/
   private static Map<String, Integer> insertPermissions() throws QException
   {
      List<QRecord> permissionRecords = new InsertAction().execute(new InsertInput(Permission.TABLE_NAME).withRecordEntities(List.of(
         new Permission().withName("a"),
         new Permission().withName("b"),
         new Permission().withName("c")
      ))).getRecords();
      Map<String, Integer> permissionMap = CollectionUtils.listToMap(permissionRecords, r -> r.getValueString("name"), r -> r.getValueInteger("id"));
      return permissionMap;
   }



   /***************************************************************************
    **
    ***************************************************************************/
   private static Integer insertUser(String emailPrefix) throws QException
   {
      QRecord user   = new InsertAction().executeForRecord(new InsertInput(User.TABLE_NAME).withRecordEntity(new User().withEmail(emailPrefix + "@test.com").withFullName("Test")));
      Integer userId = user.getValueInteger("id");
      return userId;
   }



   /***************************************************************************
    **
    ***************************************************************************/
   private static Integer insertRole(String name) throws QException
   {
      QRecord role   = new InsertAction().executeForRecord(new InsertInput(Role.TABLE_NAME).withRecordEntity(new Role().withName(name)));
      Integer roleId = role.getValueInteger("id");
      return roleId;
   }



   /***************************************************************************
    **
    ***************************************************************************/
   private static Integer insertUserPermissionInt(Integer userId, Integer permissionId) throws QException
   {
      QRecord userPermissionInt   = new InsertAction().executeForRecord(new InsertInput(UserPermissionInt.TABLE_NAME).withRecordEntity(new UserPermissionInt().withUserId(userId).withPermissionId(permissionId)));
      Integer userPermissionIntId = userPermissionInt.getValueInteger("id");
      return userPermissionIntId;
   }



   /***************************************************************************
    ** A full invalidation must also discard cached memberships after an external change.
    ***************************************************************************/
   @Test
   void fullFlushReloadsRevokedMemberships() throws Exception
   {
      Integer userId = insertUser("flush");
      Integer roleId = insertRole("former role");
      insertUserRoleInt(userId, roleId);
      assertEquals(Set.of(roleId), permissionManager.getRoleIdsForUser(userId));

      removeMembershipsInDatabase();
      permissionManager.flushAllCache();
      assertEquals(Set.of(), permissionManager.getRoleIdsForUser(userId));
   }



   /***************************************************************************
    ** An application with an empty database cannot inherit grants for reused IDs.
    ***************************************************************************/
   @Test
   void isolatesGrantsAcrossInstances() throws Exception
   {
      Integer userId = insertUser("first");
      Integer roleId = insertRole("first role");
      insertUserRoleInt(userId, roleId);
      insertRolePermissionInt(roleId, insertPermissions().get("a"));
      assertEquals(Set.of("a"), permissionManager.getEffectivePermissionsForUser(userId));
      assertEquals(Set.of("a"), permissionManager.getEffectivePermissionsForRoles(Set.of(roleId)));
      assertEquals(Set.of(roleId), permissionManager.getRoleIdsForUser(userId));

      startInstance();
      assertEquals(Set.of(), permissionManager.getEffectivePermissionsForUser(userId));
      assertEquals(Set.of(), permissionManager.getEffectivePermissionsForRoles(Set.of(roleId)));
      assertEquals(Set.of(), permissionManager.getRoleIdsForUser(userId));
   }



   /***************************************************************************
    ** Changing a returned permission set must not grant access on subsequent lookups.
    ***************************************************************************/
   @Test
   void callersCannotChangeCachedGrants() throws QException
   {
      Integer userId = insertUser("snapshot");
      Integer roleId = insertRole("snapshot role");
      insertUserRoleInt(userId, roleId);
      insertRolePermissionInt(roleId, insertPermissions().get("a"));
      permissionManager.getEffectivePermissionsForUser(userId).add("extra");
      permissionManager.getEffectivePermissionsForRoles(Set.of(roleId)).clear();
      permissionManager.getRoleIdsForUser(userId).clear();
      assertEquals(Set.of(roleId), permissionManager.getRoleIdsForUser(userId));
      assertEquals(Set.of("a"), permissionManager.getEffectivePermissionsForRoles(Set.of(roleId)));
      assertEquals(Set.of("a"), permissionManager.getEffectivePermissionsForUser(userId));
   }


   /***************************************************************************
    ** Permission names are the grants consumed by the application.
    ***************************************************************************/
   @Test
   void permissionNameChangesRevokeThePreviousGrant() throws QException
   {
      Integer userId = insertUser("rename");
      Integer roleId = insertRole("rename role");
      Integer permissionId = insertPermissions().get("a");
      insertUserRoleInt(userId, roleId);
      insertRolePermissionInt(roleId, permissionId);
      assertEquals(Set.of("a"), permissionManager.getEffectivePermissionsForRoles(Set.of(roleId)));
      assertEquals(Set.of("a"), permissionManager.getEffectivePermissionsForUser(userId));

      new UpdateAction().execute(new UpdateInput(Permission.TABLE_NAME).withRecord(new Permission()
         .withId(permissionId).withName("renamed").toQRecordOnlyChangedFields(true)));
      assertEquals(Set.of("renamed"), permissionManager.getEffectivePermissionsForRoles(Set.of(roleId)));
      assertEquals(Set.of("renamed"), permissionManager.getEffectivePermissionsForUser(userId));
   }



   /***************************************************************************
    ** Removing a permission must also revoke a direct user grant.
    ***************************************************************************/
   @Test
   void deletingPermissionRevokesDirectGrant() throws QException
   {
      Integer userId = insertUser("delete");
      Integer permissionId = insertPermissions().get("a");
      insertUserPermissionInt(userId, permissionId);
      assertEquals(Set.of("a"), permissionManager.getEffectivePermissionsForUser(userId));
      new DeleteAction().execute(new DeleteInput(Permission.TABLE_NAME).withPrimaryKey(permissionId));
      assertEquals(Set.of(), permissionManager.getEffectivePermissionsForUser(userId));
   }
}
