/* =====================================================================
   PTIT One — master/11-outbox.sql   (-On MASTER)
   ---------------------------------------------------------------------
   Hộp thư đi của Master — vòng đời sinh viên/giảng viên qua Outbox (C2)
   và `ThongBaoDaGui` (master/09) đều ghi/đọc bảng này. Cùng DDL với
   site/10, KHÔNG nhân bản: mỗi nút tự sinh sự kiện riêng của nó.

   THIẾU SÓT ĐÃ VẤP: master/10-vai-tro.sql có sẵn
   `GRANT SELECT ON dbo.OutboxSuKien`, nhưng không script nào trong
   db/master TẠO bảng này — MasterOutboxWorker chạy thì gãy với
   "Invalid object name 'dbo.OutboxSuKien'" ngay khi bật profile
   distributed, dù mọi thứ khác đã đúng.

   CHẠY: .\run.ps1 -Script master\11-outbox.sql -On MASTER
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

IF OBJECT_ID(N'dbo.OutboxSuKien', N'U') IS NULL
BEGIN
    CREATE TABLE dbo.OutboxSuKien (
        EventId uniqueidentifier NOT NULL,
        LoaiSuKien varchar(50) NOT NULL,
        KhoaThucThe varchar(200) NOT NULL,
        NoiDung nvarchar(max) NOT NULL,
        Version bigint NOT NULL,
        TrangThai varchar(20) NOT NULL CONSTRAINT DF_OutboxSuKien_TrangThai DEFAULT ('PENDING'),
        SoLanThu int NOT NULL CONSTRAINT DF_OutboxSuKien_SoLanThu DEFAULT (0),
        ThoiDiemTao datetime2(0) NOT NULL CONSTRAINT DF_OutboxSuKien_Tao DEFAULT (SYSUTCDATETIME()),
        ThoiDiemXuLy datetime2(0) NULL,
        CONSTRAINT PK_OutboxSuKien PRIMARY KEY NONCLUSTERED (EventId)
    );
    PRINT '  [+] dbo.OutboxSuKien';
END
ELSE PRINT '  [=] dbo.OutboxSuKien';
GO

SET NOEXEC OFF;
GO
