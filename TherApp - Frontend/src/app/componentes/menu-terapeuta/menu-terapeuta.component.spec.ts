import { ComponentFixture, TestBed } from '@angular/core/testing';

import { MenuTerapeutaComponent } from './menu-terapeuta.component';

describe('MenuTerapeutaComponent', () => {
  let component: MenuTerapeutaComponent;
  let fixture: ComponentFixture<MenuTerapeutaComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      declarations: [MenuTerapeutaComponent]
    })
    .compileComponents();

    fixture = TestBed.createComponent(MenuTerapeutaComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
