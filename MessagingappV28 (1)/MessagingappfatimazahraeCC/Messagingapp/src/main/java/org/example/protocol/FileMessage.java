package org.example.protocol;
import java.io.Serializable;
public class FileMessage implements Serializable {
    private static final long serialVersionUID = 2L;

    private String sender;
    private String receiver;
    private String fileName;
    private String fileType;   // ← ajouté
    private long   fileSize;
    private byte[] data;

    public FileMessage(String sender, String receiver,
                       String fileName, String fileType, byte[] data) {
        this.sender   = sender;
        this.receiver = receiver;
        this.fileName = fileName;
        this.fileType = fileType;
        this.fileSize = data.length;  // ← calculé automatiquement
        this.data     = data;
    }

    public String getSender()   { return sender; }
    public String getReceiver() { return receiver; }
    public String getFileName() { return fileName; }
    public String getFileType() { return fileType; }
    public long   getFileSize() { return fileSize; }
    public byte[] getData()     { return data; }
}