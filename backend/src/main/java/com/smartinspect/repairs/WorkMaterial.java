package com.smartinspect.repairs;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

@Embeddable
class WorkMaterial {
    @Column(nullable=false,length=16) private String kind;
    @Column(nullable=false,length=120) private String name;
    @Column(nullable=false) private int quantity;
    @Column(nullable=false,length=20) private String unit;
    protected WorkMaterial() {}
    WorkMaterial(String kind,String name,int quantity,String unit){this.kind=kind;this.name=name;this.quantity=quantity;this.unit=unit;}
    String getKind(){return kind;} String getName(){return name;} int getQuantity(){return quantity;} String getUnit(){return unit;}
}
