/* =====================================================================
   PTIT One — master/12-grant-thuc-thi.sql   (-On MASTER)
   ---------------------------------------------------------------------
   Cấp quyền EXECUTE cho ptitone_api trên các stored procedure của Master
   (06-08). Script 06/07/08 chỉ CREATE PROCEDURE, không GRANT ai cả — và
   master/10-vai-tro.sql cũng không đụng tới, vì r_AdminMaster ở đó chỉ có
   u_demo_master (WITHOUT LOGIN) làm thành viên, không phải ptitone_api.

   THIẾU SÓT ĐÃ VẤP: deploy thật lần đầu, gọi /reports/summary (dùng
   sp_ThongKeTongQuan) báo "The EXECUTE permission was denied" dù
   ptitone_api đã có db_datareader/db_datawriter — hai role đó không cấp
   EXECUTE trên procedure.

   CHẠY: .\run.ps1 -Script master\12-grant-thuc-thi.sql -On MASTER
   ===================================================================== */
SET NOCOUNT ON;
SET XACT_ABORT ON;
GO

IF DB_NAME() <> N'$(DbMaster)'
BEGIN
    RAISERROR(N'Script nay CHI chay tren $(DbMaster).', 16, 1);
    SET NOEXEC ON;
END
GO

DECLARE @proc SYSNAME, @sql NVARCHAR(400);
DECLARE c CURSOR LOCAL FAST_FORWARD FOR
    SELECT Ten FROM (VALUES
        (N'sp_ChuyenCoSoSinhVien'),
        (N'sp_BaoCaoPhanBoDiem'), (N'sp_BaoCaoSiSoMon'),
        (N'sp_BaoCaoSinhVienLienCoSo'), (N'sp_BaoCaoTiLeLopDay'),
        (N'sp_ThongKeTheoMon'), (N'sp_ThongKeTongQuan')) t(Ten);
OPEN c; FETCH NEXT FROM c INTO @proc;
WHILE @@FETCH_STATUS = 0
BEGIN
    IF OBJECT_ID(N'dbo.' + @proc, N'P') IS NOT NULL
    BEGIN
        SET @sql = N'GRANT EXECUTE ON dbo.' + QUOTENAME(@proc) + N' TO ptitone_api;';
        EXEC (@sql);
        PRINT '  [+] EXECUTE dbo.' + @proc + ' -> ptitone_api';
    END
    ELSE PRINT '  [=] dbo.' + @proc + ' chua ton tai, bo qua';
    FETCH NEXT FROM c INTO @proc;
END
CLOSE c; DEALLOCATE c;
GO

SET NOEXEC OFF;
GO
